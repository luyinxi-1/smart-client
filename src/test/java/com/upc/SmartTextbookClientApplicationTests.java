package com.upc;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import static com.upc.common.utils.RestTemplateUtil.downloadFile;

@SpringBootTest
class SmartTextbookClientApplicationTests {

    @Test
    void contextLoads() {
    }


    @Test
    void test() {
        String fileURL = "http://60.217.79.210:8088/upload/public/picture/20251129/b820a78e-749e-4f44-bde0-5c005aea32a.jpg"; // 图片或视频的 URL

        downloadFile(fileURL);
    }

}
