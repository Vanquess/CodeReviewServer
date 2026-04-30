package com.example.codereview;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.core.env.Environment;
import org.springframework.scheduling.annotation.EnableScheduling;

import java.net.InetAddress;
import java.net.UnknownHostException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

@Slf4j
@SpringBootApplication
@EnableScheduling
public class CodeReviewServerApplication implements ApplicationRunner {

    private final Environment environment;

    public CodeReviewServerApplication(Environment environment) {
        this.environment = environment;
    }

    public static void main(String[] args) {
        SpringApplication.run(CodeReviewServerApplication.class, args);
    }

    @Override
    public void run(ApplicationArguments args) throws UnknownHostException {
        String host = InetAddress.getLocalHost().getHostAddress();
        String port = environment.getProperty("server.port", "8080");
        String date = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
        
        log.info("");
        log.info("╔═══════════════════════════════════════════════════════════════╗");
        log.info("║                    Code Review Server                          ║");
        log.info("╠═══════════════════════════════════════════════════════════════╣");
        log.info("║  启动时间: {}                             ║", date);
        log.info("║  本地访问: http://localhost:{}/                                    ║", port);
        log.info("║  网络访问: http://{}:{}/                                    ║", host, port);
        log.info("║  API文档:  http://{}:{}/api/analysis/repositories          ║", host, port);
        log.info("╚═══════════════════════════════════════════════════════════════╝");
        log.info("");
        log.info("🚀 项目启动成功，访问地址如上！");
        log.info("");
    }
}