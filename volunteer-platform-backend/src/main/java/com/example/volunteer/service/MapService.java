package com.example.volunteer.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.volunteer.common.BizException;
import com.example.volunteer.config.LoginUser;
import com.example.volunteer.config.UserContext;
import com.example.volunteer.entity.Activity;
import com.example.volunteer.entity.ActivityType;
import com.example.volunteer.entity.Signup;
import com.example.volunteer.entity.User;
import com.example.volunteer.mapper.ActivityMapper;
import com.example.volunteer.mapper.ActivityTypeMapper;
import com.example.volunteer.mapper.SignupMapper;
import com.example.volunteer.mapper.UserMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 地图与路线规划服务
 * 集成百度地图 API，提供地址解析（地理编码）、活动位置展示、多点驾车路线规划等功能。
 * 支持 GPS 坐标校验和 POI 搜索兜底。
 */
@Service
public class MapService {
    private final ActivityMapper activityMapper;
    private final ActivityTypeMapper activityTypeMapper;
    private final SignupMapper signupMapper;
    private final UserMapper userMapper;
    private final RestTemplate restTemplate = new RestTemplate();

    @Value("${baidu.map.ak:NckI4NGfxjFlRigmLpAGPWaCkYkOOu2i}")
    private String baiduAk;

    /**
     * 构造函数，注入活动、分类、报名、用户四个 Mapper。
     */
    public MapService(ActivityMapper activityMapper, ActivityTypeMapper activityTypeMapper, SignupMapper signupMapper, UserMapper userMapper) {
        this.activityMapper = activityMapper;
        this.activityTypeMapper = activityTypeMapper;
        this.signupMapper = signupMapper;
        this.userMapper = userMapper;
    }

    /**
     * 获取路线规划起点。登录用户返回其学院名称，未登录返回"学校出发点"。
     * @return Map 包含 name 字段
     */
    public Map<String, Object> routeOrigin() {
        LoginUser login = UserContext.get();
        if (login != null) {
            User user = userMapper.selectById(login.getId());
            if (user != null && StringUtils.hasText(user.getCollege())) return mapOf("name", user.getCollege());
        }
        return mapOf("name", "学校出发点");
    }

    /**
     * 查询单个活动的位置信息（含 GPS 坐标、分类名称、活动状态等）。
     * @param activityId 活动ID
     * @return 活动位置 VO
     */
    public Map<String, Object> activityLocation(Long activityId) {
        Activity activity = activityMapper.selectById(activityId);
        if (activity == null || Objects.equals(activity.getDeleted(), 1)) throw new BizException("活动不存在");
        return locationVo(activity);
    }

    /**
     * 查询当前用户已报名且未结束（或最近一天内结束）的活动位置列表。
     * @return 活动位置 VO 列表
     */
    public List<Map<String, Object>> myActivityLocations() {
        LoginUser login = UserContext.require();
        return signupMapper.selectList(new LambdaQueryWrapper<Signup>()
                        .eq(Signup::getStudentId, login.getId())
                        .eq(Signup::getAuditStatus, "approved"))
                .stream()
                .map(s -> activityMapper.selectById(s.getActivityId()))
                .filter(a -> a != null && !Objects.equals(a.getDeleted(), 1))
                .filter(a -> a.getEndTime() == null || !a.getEndTime().isBefore(LocalDateTime.now().minusDays(1)))
                .map(this::locationVo)
                .collect(Collectors.toList());
    }

    /**
     * 查询所有正在报名的活动位置（用于地图标注展示）。
     * @return 活动位置 VO 列表
     */
    public List<Map<String, Object>> recruitingActivityLocations() {
        return activityMapper.selectList(new LambdaQueryWrapper<Activity>()
                        .eq(Activity::getDeleted, 0)
                        .eq(Activity::getStatus, "报名中")
                        .and(w -> w.isNull(Activity::getEndTime).or().gt(Activity::getEndTime, LocalDateTime.now()))
                        .orderByAsc(Activity::getStartTime))
                .stream()
                .map(this::locationVo)
                .collect(Collectors.toList());
    }

    /**
     * 地址→GPS 坐标转换（百度地图地理编码 API），失败时降级为 POI 地点搜索。
     * @param address 地址文本
     * @param city    城市名（默认湛江市）
     * @return Map 包含 name、lng、lat
     */
    public Map<String, Object> geocode(String address, String city) {
        if (!StringUtils.hasText(address)) throw new BizException("地址不能为空");
        String url = UriComponentsBuilder.fromHttpUrl("https://api.map.baidu.com/geocoding/v3/")
                .queryParam("address", address)
                .queryParam("city", StringUtils.hasText(city) ? city : "湛江市")
                .queryParam("output", "json")
                .queryParam("ak", baiduAk)
                .build(false)
                .toUriString();
        Map<?, ?> response = restTemplate.getForObject(url, Map.class);
        if (Objects.equals(number(response, "status"), 0D)) {
            Map<?, ?> result = asMap(response == null ? null : response.get("result"));
            Map<?, ?> location = asMap(result.get("location"));
            return pointVo(address, number(location, "lng"), number(location, "lat"));
        }
        return searchPlacePoint(address, city);
    }

    /**
     * 多点驾车路线规划。接收途经点列表（支持地址或坐标），分段调用百度地图驾车路线 API，
     * 汇总返回总距离、总时间、完整路径坐标。
     * @param body 包含 points（途经点列表）和 city（城市名）
     * @return Map 包含 points、segments、totalDistance、totalDuration、fullPath
     */
    @SuppressWarnings("unchecked")
    public Map<String, Object> routePlan(Map<String, Object> body) {
        List<Map<String, Object>> rawPoints = (List<Map<String, Object>>) body.get("points");
        String city = String.valueOf(body.getOrDefault("city", "湛江市"));
        if (rawPoints == null || rawPoints.size() < 2) throw new BizException("路线至少需要起点和终点");

        List<Map<String, Object>> points = new ArrayList<>();
        for (Map<String, Object> raw : rawPoints) points.add(resolvePoint(raw, city));

        List<Map<String, Object>> segments = new ArrayList<>();
        List<Map<String, Object>> fullPath = new ArrayList<>();
        double totalDistance = 0;
        double totalDuration = 0;

        for (int i = 0; i < points.size() - 1; i++) {
            Map<String, Object> segment = driving(points.get(i), points.get(i + 1), i + 1);
            totalDistance += number(segment, "distance");
            totalDuration += number(segment, "duration");
            appendPath(fullPath, castList(segment.get("path")));
            segments.add(segment);
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("points", points);
        result.put("segments", segments);
        result.put("totalDistance", totalDistance);
        result.put("totalDuration", totalDuration);
        result.put("fullPath", fullPath);
        result.put("coordType", "BD09");
        return result;
    }

    /**
     * POI 地点搜索（百度地图 Place API），作为地理编码失败时的兜底。
     */
    private Map<String, Object> searchPlacePoint(String address, String city) {
        String url = UriComponentsBuilder.fromHttpUrl("https://api.map.baidu.com/place/v2/search")
                .queryParam("query", address)
                .queryParam("region", StringUtils.hasText(city) ? city : "湛江市")
                .queryParam("city_limit", "true")
                .queryParam("output", "json")
                .queryParam("ak", baiduAk)
                .build(false)
                .toUriString();
        Map<?, ?> response = restTemplate.getForObject(url, Map.class);
        if (!Objects.equals(number(response, "status"), 0D)) throw new BizException("未找到该地址，请输入更具体的地点名称");
        List<?> results = asList(response == null ? null : response.get("results"));
        if (results.isEmpty()) throw new BizException("未找到该地址，请输入更具体的地点名称");
        Map<?, ?> first = asMap(results.get(0));
        Map<?, ?> location = asMap(first.get("location"));
        Object nameValue = first.get("name");
        return pointVo(nameValue == null ? address : String.valueOf(nameValue), number(location, "lng"), number(location, "lat"));
    }

    /**
     * 解析路线途经点，支持地址文本或直接 GPS 坐标两种输入方式。
     */
    private Map<String, Object> resolvePoint(Map<String, Object> raw, String city) {
        String address = text(raw, "address", "location", "name", "title");
        if (StringUtils.hasText(address)) return geocode(address, city);
        Double lng = number(raw, "lng", "longitude", "lon");
        Double lat = number(raw, "lat", "latitude");
        String name = text(raw, "name", "title");
        if (valid(lng, lat)) return pointVo(name, lng, lat);
        throw new BizException("地点地址不能为空");
    }

    /**
     * 调用百度地图驾车路线规划 API，返回单段路线数据。
     */
    private Map<String, Object> driving(Map<String, Object> start, Map<String, Object> end, int index) {
        String url = UriComponentsBuilder.fromHttpUrl("https://api.map.baidu.com/directionlite/v1/driving")
                .queryParam("origin", start.get("lat") + "," + start.get("lng"))
                .queryParam("destination", end.get("lat") + "," + end.get("lng"))
                .queryParam("ak", baiduAk)
                .build(false)
                .toUriString();
        Map<?, ?> response = restTemplate.getForObject(url, Map.class);
        Map<?, ?> result = asMap(response == null ? null : response.get("result"));
        List<?> routes = asList(result.get("routes"));
        Map<?, ?> route = routes.isEmpty() ? Collections.emptyMap() : asMap(routes.get(0));
        List<Map<String, Object>> path = parseStepsPath(asList(route.get("steps")));
        if (path.isEmpty()) path = Arrays.asList(pointVo(null, number(start, "lng"), number(start, "lat")), pointVo(null, number(end, "lng"), number(end, "lat")));

        Map<String, Object> segment = new LinkedHashMap<>();
        segment.put("index", index);
        segment.put("startName", start.get("name"));
        segment.put("endName", end.get("name"));
        segment.put("distance", number(route, "distance"));
        segment.put("duration", number(route, "duration"));
        segment.put("path", path);
        return segment;
    }

    /**
     * 解析驾车路线步骤中的路径坐标串（格式："lng,lat;lng,lat;..."）。
     */
    private List<Map<String, Object>> parseStepsPath(List<?> steps) {
        List<Map<String, Object>> path = new ArrayList<>();
        for (Object item : steps) {
            Object pathValue = asMap(item).get("path");
            String rawPath = pathValue == null ? "" : String.valueOf(pathValue);
            for (String pair : rawPath.split(";")) {
                String[] arr = pair.split(",");
                if (arr.length != 2) continue;
                try {
                    path.add(pointVo(null, Double.parseDouble(arr[0]), Double.parseDouble(arr[1])));
                } catch (NumberFormatException ignored) {
                }
            }
        }
        return path;
    }

    /**
     * 路径坐标去重拼接，避免相邻重复点。
     */
    private void appendPath(List<Map<String, Object>> fullPath, List<Map<String, Object>> path) {
        for (Map<String, Object> point : path) {
            if (!fullPath.isEmpty()) {
                Map<String, Object> last = fullPath.get(fullPath.size() - 1);
                if (Objects.equals(last.get("lng"), point.get("lng")) && Objects.equals(last.get("lat"), point.get("lat"))) continue;
            }
            fullPath.add(point);
        }
    }

    /**
     * 活动实体转为位置 VO，包含坐标、分类名称、时间、状态等。
     */
    private Map<String, Object> locationVo(Activity a) {
        ActivityType type = a.getTypeId() == null ? null : activityTypeMapper.selectById(a.getTypeId());
        String typeName = type == null ? null : type.getTypeName();
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("activityId", a.getId());
        m.put("title", a.getTitle());
        m.put("address", a.getLocation());
        m.put("location", a.getLocation());
        m.put("lng", a.getLongitude());
        m.put("lat", a.getLatitude());
        m.put("longitude", a.getLongitude());
        m.put("latitude", a.getLatitude());
        m.put("typeId", a.getTypeId());
        m.put("type_id", a.getTypeId());
        m.put("typeName", typeName);
        m.put("type_name", typeName);
        m.put("startTime", a.getStartTime());
        m.put("endTime", a.getEndTime());
        m.put("status", a.getStatus());
        return m;
    }

    /** 构建坐标点 VO */
    private Map<String, Object> pointVo(String name, Double lng, Double lat) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("name", name);
        m.put("lng", lng);
        m.put("lat", lat);
        return m;
    }

    /** 构建单键值对 Map */
    private Map<String, Object> mapOf(String key, Object value) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put(key, value);
        return map;
    }

    /** 校验 GPS 坐标是否有效（非空且为有限数） */
    private boolean valid(Double lng, Double lat) {
        return lng != null && lat != null && Double.isFinite(lng) && Double.isFinite(lat);
    }

    /** 从 Map 中按优先级获取第一个非空文本值 */
    private String text(Map<String, Object> map, String... keys) {
        for (String key : keys) {
            Object value = map == null ? null : map.get(key);
            if (StringUtils.hasText(value == null ? null : String.valueOf(value))) return String.valueOf(value);
        }
        return null;
    }

    /** 从 Map 中按优先级获取第一个数值 */
    private Double number(Map<?, ?> map, String... keys) {
        for (String key : keys) {
            Object value = map == null ? null : map.get(key);
            if (value instanceof Number) return ((Number) value).doubleValue();
            if (value != null) try { return Double.parseDouble(String.valueOf(value)); } catch (NumberFormatException ignored) {}
        }
        return null;
    }

    /** 安全类型转换为 Map */
    @SuppressWarnings("unchecked")
    private Map<?, ?> asMap(Object value) {
        return value instanceof Map ? (Map<?, ?>) value : Collections.emptyMap();
    }

    /** 安全类型转换为 List */
    private List<?> asList(Object value) {
        return value instanceof List ? (List<?>) value : Collections.emptyList();
    }

    /** 安全类型转换为 List<Map> */
    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> castList(Object value) {
        return value instanceof List ? (List<Map<String, Object>>) value : Collections.emptyList();
    }
}
