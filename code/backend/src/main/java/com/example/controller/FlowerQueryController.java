package com.example.controller;

import com.example.common.Result;
import com.example.entity.FlowerSearchCriteria;
import com.example.service.FlowerQueryService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

@RestController
@RequestMapping("/flower")
public class FlowerQueryController {
    private final FlowerQueryService service;

    public FlowerQueryController(FlowerQueryService service) {
        this.service = service;
    }

    @GetMapping("/search")
    public Result search(@RequestParam(name = "keyword", required = false) String keyword,
                         @RequestParam(name = "theme", required = false) String theme,
                         @RequestParam(name = "color", required = false) String color,
                         @RequestParam(name = "festival", required = false) String festival,
                         @RequestParam(name = "minPrice", required = false) String minPrice,
                         @RequestParam(name = "maxPrice", required = false) String maxPrice,
                         @RequestParam(name = "sort", defaultValue = "newest") String sort,
                         @RequestParam(name = "page", defaultValue = "1") int page) {
        var criteria = new FlowerSearchCriteria(keyword, theme, color, festival,
                FlowerSearchCriteria.parsePrice(minPrice), FlowerSearchCriteria.parsePrice(maxPrice), sort);
        return Result.success(service.search(criteria, page));
    }

    @GetMapping("/filter-options")
    public Result filterOptions() {
        return Result.success(service.filterOptions());
    }

    @GetMapping("/detail/{id}")
    public ResponseEntity<Result> detail(@PathVariable("id") int id) {
        if (id < 1) {
            return error(HttpStatus.BAD_REQUEST, "花束编号无效");
        }
        return service.find(id).map(entry -> ResponseEntity.ok(Result.success(entry)))
                .orElseGet(() -> error(HttpStatus.NOT_FOUND, "花束不存在"));
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<Result> invalidNumber(MethodArgumentTypeMismatchException ex) {
        String message = "id".equals(ex.getName()) ? "花束编号无效" : "请输入有效的页码";
        return error(HttpStatus.BAD_REQUEST, message);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Result> invalidArguments(IllegalArgumentException ex) {
        return error(HttpStatus.BAD_REQUEST, ex.getMessage());
    }

    private static ResponseEntity<Result> error(HttpStatus status, String message) {
        Result result = Result.error(message);
        result.setCode(Integer.toString(status.value()));
        return ResponseEntity.status(status).body(result);
    }
}
