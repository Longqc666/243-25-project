package com.example.controller;

import com.example.exception.GlobalExceptionHandler;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

/**
 * 上传接口测试：空文件、扩展名、大小、伪造图片内容都必须被拒绝。
 */
class FileControllerTest {

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new FileController())
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void rejectsEmptyFile() throws Exception {
        MockMultipartFile file = new MockMultipartFile("file", "rose.png", "image/png", new byte[0]);

        mockMvc.perform(multipart("/files/upload").file(file))
                .andExpect(jsonPath("$.code").value("400"))
                .andExpect(jsonPath("$.msg").value("请选择要上传的图片"));
    }

    @Test
    void rejectsUnsupportedExtension() throws Exception {
        MockMultipartFile file = new MockMultipartFile("file", "shell.txt", "text/plain",
                "not an image".getBytes());

        mockMvc.perform(multipart("/files/upload").file(file))
                .andExpect(jsonPath("$.code").value("400"))
                .andExpect(jsonPath("$.msg").value("图片只支持 jpg/jpeg/png 格式"));
    }

    @Test
    void rejectsOversizedImage() throws Exception {
        byte[] bytes = new byte[2 * 1024 * 1024 + 1];
        bytes[0] = (byte) 0xFF;
        bytes[1] = (byte) 0xD8;
        bytes[2] = (byte) 0xFF;
        MockMultipartFile file = new MockMultipartFile("file", "big.jpg", "image/jpeg", bytes);

        mockMvc.perform(multipart("/files/upload").file(file))
                .andExpect(jsonPath("$.code").value("400"))
                .andExpect(jsonPath("$.msg").value("图片不能超过 2MB"));
    }

    @Test
    void rejectsFakeImageContent() throws Exception {
        MockMultipartFile file = new MockMultipartFile("file", "fake.jpg", "image/jpeg",
                "still not an image".getBytes());

        mockMvc.perform(multipart("/files/upload").file(file))
                .andExpect(jsonPath("$.code").value("400"))
                .andExpect(jsonPath("$.msg").value("文件内容不是有效的 jpg/png 图片"));
    }

    @Test
    void rejectsPathTraversalDownload() throws Exception {
        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                        .get("/files/download/..%2Fsecret.txt"))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isBadRequest());
    }
}
