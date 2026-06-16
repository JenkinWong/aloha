package com.aloha.controller;

import com.aloha.common.BusinessException;
import com.aloha.common.GlobalExceptionHandler;
import com.aloha.model.vo.CoffeeBeanVO;
import com.aloha.service.CoffeeBeanService;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.http.HttpMessageConvertersAutoConfiguration;
import org.springframework.boot.autoconfigure.jackson.JacksonAutoConfiguration;
import org.springframework.boot.autoconfigure.web.servlet.WebMvcAutoConfiguration;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(classes = {
        CoffeeBeanController.class,
        GlobalExceptionHandler.class,
        JacksonAutoConfiguration.class,
        HttpMessageConvertersAutoConfiguration.class,
        WebMvcAutoConfiguration.class
})
@AutoConfigureMockMvc(addFilters = false)
@Import(GlobalExceptionHandler.class)
@DisplayName("CoffeeBeanController 单元测试")
class CoffeeBeanControllerTest {

    private static final Long USER_ID = 1L;

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private CoffeeBeanService coffeeBeanService;

    @BeforeEach
    void setUp() {
        SecurityContextHolder.clearContext();
        setMockUserId(USER_ID);
    }

    private CoffeeBeanVO buildVO() {
        return CoffeeBeanVO.builder()
                .id(1L)
                .name("埃塞俄比亚 耶加雪菲")
                .netWeight(200)
                .price(new BigDecimal("88.00"))
                .roaster("Blue Bottle")
                .estate("果丁丁")
                .origin("埃塞俄比亚")
                .process("水洗")
                .variety("原生种")
                .roastLevel("浅烘")
                .flavorNotes("柑橘、茉莉花")
                .isSingleOrigin(1)
                .createTime("2026-06-01")
                .updateTime("2026-06-10")
                .build();
    }

    // ==================== 分页列表 ====================

    @Nested
    @DisplayName("GET /api/v1/coffee-beans")
    class ListBeans {

        @Test
        @DisplayName("默认分页查询 → 200")
        void list_defaultParams_return200() throws Exception {
            Page<CoffeeBeanVO> page = new Page<>(1, 10);
            page.setRecords(List.of(buildVO()));
            page.setTotal(1);
            when(coffeeBeanService.page(eq(USER_ID), any())).thenReturn(page);

            mockMvc.perform(get("/api/v1/coffee-beans"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200))
                    .andExpect(jsonPath("$.data.total").value(1))
                    .andExpect(jsonPath("$.data.records[0].name").value("埃塞俄比亚 耶加雪菲"));

            verify(coffeeBeanService).page(eq(USER_ID), any());
        }
    }

    // ==================== 归档列表 ====================

    @Nested
    @DisplayName("GET /api/v1/coffee-beans/archived")
    class ArchivedList {

        @Test
        @DisplayName("查询归档列表 → 200")
        void archivedList_defaultParams_return200() throws Exception {
            Page<CoffeeBeanVO> page = new Page<>(1, 10);
            page.setRecords(List.of(buildVO()));
            page.setTotal(1);
            when(coffeeBeanService.archivedPage(eq(USER_ID), any())).thenReturn(page);

            mockMvc.perform(get("/api/v1/coffee-beans/archived"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200))
                    .andExpect(jsonPath("$.data.total").value(1));

            verify(coffeeBeanService).archivedPage(eq(USER_ID), any());
        }
    }

    // ==================== 详情 ====================

    @Nested
    @DisplayName("GET /api/v1/coffee-beans/{id}")
    class Detail {

        @Test
        @DisplayName("查看详情 → 200 + 返回咖啡豆信息")
        void detail_existingId_return200() throws Exception {
            CoffeeBeanVO vo = buildVO();
            when(coffeeBeanService.findById(USER_ID, 1L)).thenReturn(vo);

            mockMvc.perform(get("/api/v1/coffee-beans/1"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200))
                    .andExpect(jsonPath("$.data.name").value("埃塞俄比亚 耶加雪菲"))
                    .andExpect(jsonPath("$.data.origin").value("埃塞俄比亚"));
        }

        @Test
        @DisplayName("咖啡豆不存在 → 500 + 错误信息")
        void detail_notFound_return500() throws Exception {
            when(coffeeBeanService.findById(USER_ID, 999L))
                    .thenThrow(new BusinessException("咖啡豆不存在"));

            mockMvc.perform(get("/api/v1/coffee-beans/999"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(500))
                    .andExpect(jsonPath("$.message").value("咖啡豆不存在"));
        }
    }

    // ==================== 新增 ====================

    @Nested
    @DisplayName("POST /api/v1/coffee-beans")
    class Create {

        @Test
        @DisplayName("正常新增 → 200 + 返回创建结果")
        void create_validRequest_return200() throws Exception {
            CoffeeBeanVO vo = buildVO();
            when(coffeeBeanService.create(eq(USER_ID), any())).thenReturn(vo);

            String body = """
                    {
                        "name": "埃塞俄比亚 耶加雪菲",
                        "netWeight": 200,
                        "price": 88.00,
                        "isSingleOrigin": 1,
                        "origin": "埃塞俄比亚",
                        "process": "水洗",
                        "roastLevel": "浅烘"
                    }""";

            mockMvc.perform(post("/api/v1/coffee-beans")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(body))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200))
                    .andExpect(jsonPath("$.data.name").value("埃塞俄比亚 耶加雪菲"));
        }

        @Test
        @DisplayName("名称为空 → 400 + 校验提示")
        void create_emptyName_return400() throws Exception {
            String body = """
                    {
                        "name": "",
                        "netWeight": 200,
                        "price": 88.00,
                        "isSingleOrigin": 1
                    }""";

            mockMvc.perform(post("/api/v1/coffee-beans")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(body))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(400))
                    .andExpect(jsonPath("$.message").value("name: 名称不能为空"));

            verify(coffeeBeanService, never()).create(anyLong(), any());
        }

        @Test
        @DisplayName("价格为负数 → 400 + 校验提示")
        void create_negativePrice_return400() throws Exception {
            String body = """
                    {
                        "name": "测试豆",
                        "netWeight": 200,
                        "price": -1.00,
                        "isSingleOrigin": 1
                    }""";

            mockMvc.perform(post("/api/v1/coffee-beans")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(body))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(400))
                    .andExpect(jsonPath("$.message").value("price: 价格必须大于0"));
        }
    }

    // ==================== 编辑 ====================

    @Nested
    @DisplayName("PUT /api/v1/coffee-beans/{id}")
    class Update {

        @Test
        @DisplayName("正常编辑 → 200 + 返回更新结果")
        void update_validRequest_return200() throws Exception {
            CoffeeBeanVO vo = buildVO();
            when(coffeeBeanService.update(eq(USER_ID), eq(1L), any())).thenReturn(vo);

            String body = """
                    {
                        "name": "埃塞俄比亚 耶加雪菲 新版",
                        "netWeight": 500,
                        "price": 98.00,
                        "isSingleOrigin": 1
                    }""";

            mockMvc.perform(put("/api/v1/coffee-beans/1")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(body))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200))
                    .andExpect(jsonPath("$.data.netWeight").value(200));
        }

        @Test
        @DisplayName("编辑不存在的豆子 → 500")
        void update_notFound_return500() throws Exception {
            when(coffeeBeanService.update(eq(USER_ID), eq(999L), any()))
                    .thenThrow(new BusinessException("咖啡豆不存在"));

            String body = """
                    {
                        "name": "测试",
                        "netWeight": 200,
                        "price": 88.00,
                        "isSingleOrigin": 1
                    }""";

            mockMvc.perform(put("/api/v1/coffee-beans/999")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(body))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(500))
                    .andExpect(jsonPath("$.message").value("咖啡豆不存在"));
        }
    }

    // ==================== 删除 ====================

    @Nested
    @DisplayName("DELETE /api/v1/coffee-beans/{id}")
    class Delete {

        @Test
        @DisplayName("正常删除 → 200")
        void delete_existingId_return200() throws Exception {
            mockMvc.perform(delete("/api/v1/coffee-beans/1"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200));

            verify(coffeeBeanService).delete(USER_ID, 1L);
        }

        @Test
        @DisplayName("删除不存在的豆子 → 500")
        void delete_notFound_return500() throws Exception {
            doThrow(new BusinessException("咖啡豆不存在"))
                    .when(coffeeBeanService).delete(USER_ID, 999L);

            mockMvc.perform(delete("/api/v1/coffee-beans/999"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(500))
                    .andExpect(jsonPath("$.message").value("咖啡豆不存在"));
        }
    }

    // ==================== 克隆 ====================

    @Nested
    @DisplayName("POST /api/v1/coffee-beans/{id}/clone")
    class Clone {

        @Test
        @DisplayName("正常克隆 → 200 + 返回新豆子")
        void clone_validId_return200() throws Exception {
            CoffeeBeanVO cloned = buildVO();
            when(coffeeBeanService.clone(USER_ID, 1L)).thenReturn(cloned);

            mockMvc.perform(post("/api/v1/coffee-beans/1/clone"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200))
                    .andExpect(jsonPath("$.data.name").value("埃塞俄比亚 耶加雪菲"));
        }

        @Test
        @DisplayName("源豆子已归档 → 500")
        void clone_archived_return500() throws Exception {
            when(coffeeBeanService.clone(USER_ID, 1L))
                    .thenThrow(new BusinessException("已归档的咖啡豆不允许此操作，请先还原"));

            mockMvc.perform(post("/api/v1/coffee-beans/1/clone"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(500))
                    .andExpect(jsonPath("$.message").value("已归档的咖啡豆不允许此操作，请先还原"));
        }
    }

    // ==================== 归档 ====================

    @Nested
    @DisplayName("POST /api/v1/coffee-beans/{id}/archive")
    class Archive {

        @Test
        @DisplayName("正常归档 → 200")
        void archive_validId_return200() throws Exception {
            mockMvc.perform(post("/api/v1/coffee-beans/1/archive"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200));

            verify(coffeeBeanService).archive(USER_ID, 1L);
        }
    }

    // ==================== 还原 ====================

    @Nested
    @DisplayName("POST /api/v1/coffee-beans/{id}/restore")
    class Restore {

        @Test
        @DisplayName("正常还原 → 200")
        void restore_validId_return200() throws Exception {
            mockMvc.perform(post("/api/v1/coffee-beans/1/restore"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200));

            verify(coffeeBeanService).restore(USER_ID, 1L);
        }
    }

    // ==================== helper ====================

    private void setMockUserId(Long userId) {
        Authentication auth = mock(Authentication.class);
        when(auth.getPrincipal()).thenReturn(userId);
        SecurityContext ctx = SecurityContextHolder.createEmptyContext();
        ctx.setAuthentication(auth);
        SecurityContextHolder.setContext(ctx);
    }
}
