package com.infuq.springboot.combine;

import cn.hutool.core.collection.CollectionUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
public class Bootstrap {


    public static void start(String[] scanBasePackages,
                             String activeApplications,
                             String inactiveApplications,
                             List<String> properties) {

        Map<String, ConfigurableApplicationContext> applicationContextMap = new HashMap<>();
        try {
            // 系统属性
            System.setProperty("java.net.preferIPv4Stack", "true");

            // 扫描
            Map<String, SpringApplicationBuilder> applicationBuilderMap = BootstrapHelper.scanApplications(scanBasePackages, activeApplications, inactiveApplications, properties);
            if (CollectionUtil.isEmpty(applicationBuilderMap)) {
                BootstrapHelper.printSeparatedLog(log, "No Valid Application Need to Bootstrap!");
                return;
            }

            // 启动
            for (Map.Entry<String, SpringApplicationBuilder> entry : applicationBuilderMap.entrySet()) {
                String appName = entry.getKey();
                SpringApplicationBuilder builder = entry.getValue();
                ConfigurableApplicationContext applicationContext = builder.run(null);
                applicationContextMap.putIfAbsent(appName, applicationContext);

                String logInfo = appName + " Startup Done.";
                BootstrapHelper.printSeparatedLog(log, logInfo);
            }
            BootstrapHelper.BootstrapBanners.START.printBanner(log);


            // 关闭
            Runtime.getRuntime().addShutdownHook(new Thread(() -> {
                close(applicationContextMap);
            }));
        } catch (Exception ex) {
            BootstrapHelper.BootstrapBanners.FAIL.printBanner(log);
            log.error("All Application Startup Error!", ex);
            // 关闭
            close(applicationContextMap);
            System.exit(500);
        }
    }

    static void close(Map<String, ConfigurableApplicationContext> applicationContextMap) {
        if (CollectionUtil.isEmpty(applicationContextMap)) {
            return;
        }
        for (Map.Entry<String, ConfigurableApplicationContext> entry : applicationContextMap.entrySet()) {
            String appName = entry.getKey();
            ConfigurableApplicationContext applicationContext = entry.getValue();
            applicationContext.close();

            String logInfo = appName + " Shutdown Done.";
            BootstrapHelper.printSeparatedLog(log, logInfo);
        }
        log.info("All Application Shutdown Complete.");
    }

}

