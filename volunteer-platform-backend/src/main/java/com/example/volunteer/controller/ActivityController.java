package com.example.volunteer.controller;

import com.example.volunteer.common.Result;
import com.example.volunteer.service.ActivityService;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/activity")
public class ActivityController {
    private final ActivityService activityService;

    public ActivityController(ActivityService activityService) {
        this.activityService = activityService;
    }

    @GetMapping("/list")
    public Result<Object> list(@RequestParam Map<String, Object> params) {
        return Result.ok(activityService.list(params));
    }

    @GetMapping("/types")
    public Result<Object> types() {
        return Result.ok(activityService.types());
    }

    @PostMapping("/types")
    public Result<Void> addType(@RequestBody Map<String, Object> body) {
        activityService.addType(body);
        return Result.ok();
    }

    @PutMapping("/types/{id}")
    public Result<Void> updateType(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        activityService.updateType(id, body);
        return Result.ok();
    }

    @GetMapping("/detail/{id}")
    public Result<Map<String, Object>> detail(@PathVariable Long id) {
        return Result.ok(activityService.detail(id));
    }

    @PostMapping("/add")
    public Result<Void> add(@RequestBody Map<String, Object> body) {
        activityService.add(body);
        return Result.ok();
    }

    @PutMapping("/update")
    public Result<Void> update(@RequestBody Map<String, Object> body) {
        activityService.update(body);
        return Result.ok();
    }

    @DeleteMapping("/delete/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        activityService.delete(id);
        return Result.ok();
    }
}
