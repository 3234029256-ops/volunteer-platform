package com.example.volunteer.config;

import com.example.volunteer.entity.User;
import com.example.volunteer.mapper.UserMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;

@Component
public class JwtUtil {
    @Value("${app.jwt-secret}")
    private String secret;

    @Value("${app.jwt-expire-hours:72}")
    private long expireHours;

    private final UserMapper userMapper;

    /**
     * 方法说明：`JwtUtil` 用于完成当前类中的核心业务处理逻辑。
     * 输入：参数 `userMapper` 由控制器请求、服务层调用或内部工具方法传入。
     * 功能：完成权限校验、参数处理、数据库访问、业务计算或响应封装。
     * 输出：返回实体、集合、分页数据、Map 结构或统一 Result 响应给调用方/前端接口。
     */
    public JwtUtil(UserMapper userMapper) {
        this.userMapper = userMapper;
    }

    /**
     * 方法说明：`createToken` 用于接收新增数据，校验后写入数据库。
     * 输入：参数 `user` 由控制器请求、服务层调用或内部工具方法传入。
     * 功能：完成权限校验、参数处理、数据库访问、业务计算或响应封装。
     * 输出：返回实体、集合、分页数据、Map 结构或统一 Result 响应给调用方/前端接口。
     */
    public String createToken(User user) {
        long exp = Instant.now().plusSeconds(expireHours * 3600).getEpochSecond();
        String payload = user.getId() + ":" + user.getUsername() + ":" + user.getRole() + ":" + exp;
        return base64(payload) + "." + sign(payload);
    }

    /**
     * 方法说明：`parse` 用于转换、提取或组装业务数据，便于接口返回或内部复用。
     * 输入：参数 `token` 由控制器请求、服务层调用或内部工具方法传入。
     * 功能：完成权限校验、参数处理、数据库访问、业务计算或响应封装。
     * 输出：返回实体、集合、分页数据、Map 结构或统一 Result 响应给调用方/前端接口。
     */
    public LoginUser parse(String token) {
        if (token == null || token.trim().isEmpty() || "demo-token".equals(token)) {
            return null;
        }
        String[] parts = token.split("\\.");
        if (parts.length != 2) {
            throw new UnauthorizedException("Token 格式错误");
        }
        String payload = new String(Base64.getUrlDecoder().decode(parts[0]), StandardCharsets.UTF_8);
        if (!sign(payload).equals(parts[1])) {
            throw new UnauthorizedException("Token 签名无效");
        }
        String[] values = payload.split(":", 4);
        if (values.length != 4 || Long.parseLong(values[3]) < Instant.now().getEpochSecond()) {
            throw new UnauthorizedException("Token 已过期");
        }
        User user = userMapper.selectById(Long.valueOf(values[0]));
        if (user == null || user.getDeleted() != null && user.getDeleted() == 1) {
            throw new UnauthorizedException("用户不存在");
        }
        LoginUser loginUser = new LoginUser();
        loginUser.setId(user.getId());
        loginUser.setUsername(user.getUsername());
        loginUser.setRealName(user.getRealName());
        loginUser.setRole(user.getRole());
        return loginUser;
    }

    /**
     * 方法说明：`sign` 用于完成当前类中的核心业务处理逻辑。
     * 输入：参数 `payload` 由控制器请求、服务层调用或内部工具方法传入。
     * 功能：完成权限校验、参数处理、数据库访问、业务计算或响应封装。
     * 输出：返回实体、集合、分页数据、Map 结构或统一 Result 响应给调用方/前端接口。
     */
    private String sign(String payload) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(mac.doFinal(payload.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            throw new IllegalStateException("Token 签名失败", e);
        }
    }

    /**
     * 方法说明：`base64` 用于完成当前类中的核心业务处理逻辑。
     * 输入：参数 `text` 由控制器请求、服务层调用或内部工具方法传入。
     * 功能：完成权限校验、参数处理、数据库访问、业务计算或响应封装。
     * 输出：返回实体、集合、分页数据、Map 结构或统一 Result 响应给调用方/前端接口。
     */
    private String base64(String text) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(text.getBytes(StandardCharsets.UTF_8));
    }
}
