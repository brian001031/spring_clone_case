package com.suntask.demo.controller;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/collection")
public class DynamicCollectionController
{
    // 注入 MongoTemplate！
    @Autowired
    private MongoTemplate mongoTemplate;

    @GetMapping("/test")
    public String test() {
        System.out.println("Test endpoint hit!");
        return "Test collection success!";
    }

    @GetMapping("/{name}/all")
    public List<?> getCollection(@PathVariable String name) {
        return mongoTemplate.findAll(Object.class, name);
    }

    @GetMapping("/{name}/search")
    public List<?> searchInCollection(@PathVariable String name, @RequestParam String field, @RequestParam String value) {
        System.out.println("查詢 collection：" + name + "，欄位：" + field + "，值：" + value); // debug 用
        Object typedValue;

        //因MongoDB 原先為數字型態,若要匹配需要從字串轉為Number
        try {
            typedValue = Double.parseDouble(value);  // 統一使用 Double 避免型別不匹配
        } catch (NumberFormatException e) {
            typedValue = value; // fallback to String
        }

        Query query = new Query();
        query.addCriteria(Criteria.where(field).is(typedValue));
        return mongoTemplate.find(query, Object.class, name);
    }

    @GetMapping("/{name}/advan_search")
    public List<?> advancedSearch(
            @PathVariable String name,
            @RequestParam(required = false) Map<String, String> allParams) {

        Query query = new Query();
        List<Criteria> criteriaList = new ArrayList<>();

        for (Map.Entry<String, String> entry : allParams.entrySet()) {
            String field = entry.getKey();
            String value = entry.getValue();
            if ("_exists".equalsIgnoreCase(value)) {
                // 查欄位存在，value是 "_exists"
                criteriaList.add(Criteria.where(field).exists(true));
            } else {
                // 嘗試自動轉型判斷
                boolean isNumeric = value.matches("-?\\d+(\\.\\d+)?");
                if (isNumeric) {
                    Criteria numCrit;
                    if (value.contains(".")) {
                        Double d = Double.parseDouble(value);
                        numCrit = Criteria.where(field).is(d);
                    } else {
                        Integer i = Integer.parseInt(value);
                        numCrit = Criteria.where(field).is(i);
                    }
                    // 同時也嘗試字串版本
                    Criteria strCrit = Criteria.where(field).is(value).regex(value, "i");
                    // 使用 orOperator 包起來
                    criteriaList.add(new Criteria().orOperator(numCrit, strCrit));
                } else {
                    // 非數字，就單純字串比對
                    criteriaList.add(Criteria.where(field).is(value).regex(value,"i"));
                }
            }
        }

        if (!criteriaList.isEmpty()) {
            query.addCriteria(new Criteria().andOperator(criteriaList.toArray(new Criteria[0])));
        }

        return mongoTemplate.find(query, Object.class, name);
    }
}

