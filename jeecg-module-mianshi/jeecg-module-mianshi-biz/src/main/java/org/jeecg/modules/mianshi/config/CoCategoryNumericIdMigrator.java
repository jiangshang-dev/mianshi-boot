//package org.jeecg.modules.mianshi.config;
//
//import lombok.RequiredArgsConstructor;
//import lombok.extern.slf4j.Slf4j;
//import org.jeecg.modules.mianshi.service.CoCategoryService;
//import org.springframework.boot.ApplicationArguments;
//import org.springframework.boot.ApplicationRunner;
//import org.springframework.core.annotation.Order;
//import org.springframework.stereotype.Component;
//
//@Slf4j
//@Order(50)
//@Component
//@RequiredArgsConstructor
//public class CoCategoryNumericIdMigrator implements ApplicationRunner {
//
//    private final CoCategoryService categoryService;
//
//    @Override
//    public void run(ApplicationArguments args) {
//        int count = categoryService.remapLetterIds();
//        if (count > 0) {
//            log.info("已将 {} 个带字母的分类ID替换为 Hutool 雪花数字ID", count);
//        }
//    }
//}
