package com.infuq.springboot.combine;

import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.reflections.Reflections;
import org.reflections.scanners.Scanners;
import org.reflections.util.ConfigurationBuilder;
import org.slf4j.Logger;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.core.env.StandardEnvironment;
import com.infuq.common.annotation.CombineApplication;

import java.io.IOException;
import java.io.PrintStream;
import java.util.*;


class BootstrapHelper {

    private BootstrapHelper() { }

    static Map<String, SpringApplicationBuilder> scanApplications(String[] scanBasePackages, List<String> properties) throws IOException {
        return scanApplications(scanBasePackages, null, null, properties);
    }

    static Map<String, SpringApplicationBuilder> scanApplications(String[] scanBasePackages,
                                                                  String activeApplications,
                                                                  String inactiveApplications,
                                                                  List<String> properties) throws IOException {


        Set<String> activeApplicationSet = getAppSet(activeApplications);
        Set<String> inactiveApplicationSet = getAppSet(inactiveApplications);

        Reflections reflections = new Reflections(new ConfigurationBuilder().forPackages(scanBasePackages).addScanners(Scanners.TypesAnnotated));
        Set<Class<?>> annotatedClasses = reflections.getTypesAnnotatedWith(CombineApplication.class);

        Map<String, SpringApplicationBuilder> applicationBuilderMap = new HashMap<>(annotatedClasses.size());
        for (Class<?> clazz : annotatedClasses) {
            CombineApplication annotation = clazz.getAnnotation(CombineApplication.class);
            String appName = annotation.name().toLowerCase();
            // 判断是否加载应用
            if (!isLoadApplication(appName, activeApplicationSet, inactiveApplicationSet)) {
                continue;
            }

            String contextId = StringUtils.isEmpty(annotation.contextId()) ? appName + "-context" : annotation.contextId();
            String appConfigPathPrefix = "classpath:" + appName;

            List<String> defProperties =  new ArrayList<>();
            defProperties.add("spring.application.name=" + appName);
            defProperties.add("logging.config=" + appConfigPathPrefix + "-logback-spring.xml");
            defProperties.add("spring.config.location=" + appConfigPathPrefix + "-bootstrap.yml");
            defProperties.add("spring.main.application-context-id=" + contextId);
            defProperties.add("spring.main.allow-bean-definition-overriding=true");
            if (CollectionUtils.isNotEmpty(properties)) {
                defProperties.addAll(properties);
            }

            SpringApplicationBuilder builder = new SpringApplicationBuilder();
            builder.sources(clazz)
                    .environment(new StandardEnvironment())
                    .properties(defProperties.toArray(new String[0]))
                    .web(WebApplicationType.SERVLET)
                    .parent((ConfigurableApplicationContext) null);

            applicationBuilderMap.putIfAbsent(appName, builder);
        }

        return applicationBuilderMap;
    }


    static void printSeparatedLog(Logger logger, String info) {
        if (Objects.isNull(logger)) {
            return;
        }

        String separator = getSeparator(info);
        logger.info(separator);
        logger.info(info);
        logger.info(separator);
    }

    static String getSeparator(String info) {
        if (StringUtils.isEmpty(info)) {
            return "";
        }

        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < info.length(); i++) {
            sb.append("=");
        }

        return sb.toString();
    }

    static Set<String> getAppSet(String apps) {
        if (StringUtils.isEmpty(apps)) {
            return Collections.emptySet();
        }

        Set<String> set = new HashSet<>();
        String[] array = apps.split(",");
        for (String entry : array) {
            String appName = entry.toLowerCase();
            if (StringUtils.isEmpty(appName) || set.contains(appName)) {
                continue;
            }

            set.add(appName);
        }

        return set;
    }

    static boolean isLoadApplication(String appName, Set<String> activeApplicationSet, Set<String> inactiveApplicationSet) {
        if (StringUtils.isEmpty(appName)) {
            return false;
        }

        if (CollectionUtils.isEmpty(activeApplicationSet) && CollectionUtils.isEmpty(inactiveApplicationSet)) {
            return true;
        }

        // 既启用激活又不启用激活,优先选择启用激活
        if (!CollectionUtils.isEmpty(activeApplicationSet)) {
            return activeApplicationSet.contains(appName.toLowerCase());
        }

        if (!CollectionUtils.isEmpty(inactiveApplicationSet)) {
            return !inactiveApplicationSet.contains(appName.toLowerCase());
        }

        return true;
    }

    enum BootstrapBanners {

        START(new String[]{
                " ######  ########    ###    ########  ######## ",
                "##    ##    ##      ## ##   ##     ##    ##    ",
                "##          ##     ##   ##  ##     ##    ##    ",
                " ######     ##    ##     ## ########     ##    ",
                "      ##    ##    ######### ##   ##      ##    ",
                "##    ##    ##    ##     ## ##    ##     ##    ",
                " ######     ##    ##     ## ##     ##    ##    "}),
        FAIL(new String[]{
                " _______    ___       __   __      ",
                "|   ____|  /   \\     |  | |  |     ",
                "|  |__    /  ^  \\    |  | |  |     ",
                "|   __|  /  /_\\  \\   |  | |  |     ",
                "|  |    /  _____  \\  |  | |  `----.",
                "|__|   /__/     \\__\\ |__| |_______|"}),
        ;

        private final String[] banner;

        BootstrapBanners(String[] banner) {
            this.banner = banner;
        }

        public void printBanner(Logger logger) {
            if (this.banner != null) {
                for (String line : this.banner) {
                    logger.warn(line);
                }
            }
        }

        public void printBanner(PrintStream out) {
            if (this.banner != null) {
                for (String line : this.banner) {
                    out.println(line);
                }
            }
        }
    }
}

