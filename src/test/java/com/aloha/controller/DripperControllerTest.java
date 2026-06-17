package com.aloha.controller;

import com.aloha.common.BusinessException;
import com.aloha.common.GlobalExceptionHandler;
import com.aloha.model.vo.DripperVO;
import com.aloha.service.DripperService;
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
import java.time.LocalDate;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(classes = {
        DripperController.class,
        GlobalExceptionHandler.class,
        JacksonAutoConfiguration.class,
        HttpMessageConvertersAutoConfiguration.class,
        WebMvcAutoConfiguration.class
})
@AutoConfigureMockMvc(addFilters = false)
@Import(GlobalExceptionHandler.class)
@DisplayName("DripperController 单元测试")
class DripperControllerTest {

    private static final Long USER_ID = 1L;

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private DripperService dripperService;

    @BeforeEach
    void setUp() {
        SecurityContextHolder.clearContext();
        setMockUserId(USER_ID);
    }

    private DripperVO buildVO() {
        return DripperVO.builder()
                .id(1L)
                .name("Hario V60")
                .material("陶瓷")
                .type("锥形")
                .brand("Hario")
                .price(new BigDecimal("128.00"))
                .purchaseDate(LocalDate.of(2026, 6, 1))
                .sortOrder(0)
                .remark("经典款")
                .createTime("2026-06-01")
                .updateTime("2026-06-10")
                .build();
    }

    // ==================== 分页列表 ====================

    @Nested
    @DisplayName("GET /api/v1/drippers")
    class ListDrippers {

        @Test
        @DisplayName("默认分页查询 → 200")
        void list_defaultParams_return200() throws Exception {
            Page<DripperVO> page = new Page<>(1, 10);
            page.setRecords(List.of(buildVO()));
            page.setTotal(1);
            when(dripperService.page(eq(USER_ID), any())).thenReturn(page);

            mockMvc.perform(get("/api/v1/drippers"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200))
                    .andExpect(jsonPath("$.data.total").value(1))
                    .andExpect(jsonPath("$.data.records[0].name").value("Hario V60"));

            verify(dripperService).page(eq(USER_ID), any());
        }
    }

    // ==================== 归档列表 ====================

    @Nested
    @DisplayName("GET /api/v1/drippers/archived")
    class ArchivedList {

        @Test
        @DisplayName("查询归档列表 → 200")
        void archivedList_defaultParams_return200() throws Exception {
            Page<DripperVO> page = new Page<>(1, 10);
            page.setRecords(List.of(buildVO()));
            page.setTotal(1);
            when(dripperService.archivedPage(eq(USER_ID), any())).thenReturn(page);

            mockMvc.perform(get("/api/v1/drippers/archived"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200))
                    .andExpect(jsonPath("$.data.total").value(1));

            verify(dripperService).archivedPage(eq(USER_ID), any());
        }
    }

    // ==================== 详情 ====================

    @Nested
    @DisplayName("GET /api/v1/drippers/{id}")
    class Detail {

        @Test
        @DisplayName("查看详情 → 200 + 返回滤杯信息")
        void detail_existingId_return200() throws Exception {
            DripperVO vo = buildVO();
            when(dripperService.findById(USER_ID, 1L)).thenReturn(vo);

            mockMvc.perform(get("/api/v1/drippers/1"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200))
                    .andExpect(jsonPath("$.data.name").value("Hario V60"))
                    .andExpect(jsonPath("$.data.material").value("陶瓷"));
        }

        @Test
        @DisplayName("滤杯不存在 → 500 + 错误信息")
        void detail_notFound_return500() throws Exception {
            when(dripperService.findById(USER_ID, 999L))
                    .thenThrow(new BusinessException("滤杯不存在"));

            mockMvc.perform(get("/api/v1/drippers/999"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(500))
                    .andExpect(jsonPath("$.message").value("滤杯不存在"));
        }
    }

    // ==================== 新增 ====================

    @Nested
    @DisplayName("POST /api/v1/drippers")
    class Create {

        @Test
        @DisplayName("正常新增 → 200 + 返回创建结果")
        void create_validRequest_return200() throws Exception {
            DripperVO vo = buildVO();
            when(dripperService.create(eq(USER_ID), any())).thenReturn(vo);

            String body = """
                    {
                        "name": "Hario V60",
                        "material": "陶瓷",
                        "type": "锥形",
                        "brand": "Hario",
                        "price": 128.00,
                        "sortOrder": 0
                    }""";

            mockMvc.perform(post("/api/v1/drippers")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(body))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200))
                    .andExpect(jsonPath("$.data.name").value("Hario V60"));
        }

        @Test
        @DisplayName("名称为空 → 400 + 校验提示")
        void create_emptyName_return400() throws Exception {
            String body = """
                    {
                        "name": "",
                        "sortOrder": 0
                    }""";

            mockMvc.perform(post("/api/v1/drippers")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(body))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(400))
                    .andExpect(jsonPath("$.message").value("name: 名称不能为空"));

            verify(dripperService, never()).create(anyLong(), any());
        }

        @Test
        @DisplayName("价格为负数 → 400 + 校验提示")
        void create_negativePrice_return400() throws Exception {
            String body = """
                    {
                        "name": "测试滤杯",
                        "price": -1.00,
                        "sortOrder": 0
                    }""";

            mockMvc.perform(post("/api/v1/drippers")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(body))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(400))
                    .andExpect(jsonPath("$.message").value("price: 价格必须大于0"));
        }
    }

    // ==================== 编辑 ====================

    @Nested
    @DisplayName("PUT /api/v1/drippers/{id}")
    class Update {

        @Test
        @DisplayName("正常编辑 → 200 + 返回更新结果")
        void update_validRequest_return200() throws Exception {
            DripperVO vo = buildVO();
            when(dripperService.update(eq(USER_ID), eq(1L), any())).thenReturn(vo);

            String body = """
                    {
                        "name": "Hario V60 新版",
                        "material": "玻璃",
                        "type": "锥形",
                        "brand": "Hario",
                        "sortOrder": 1
                    }""";

            mockMvc.perform(put("/api/v1/drippers/1")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(body))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200))
                    .andExpect(jsonPath("$.data.material").value("陶瓷"));
        }

        @Test
        @DisplayName("编辑不存在的滤杯 → 500")
        void update_notFound_return500() throws Exception {
            when(dripperService.update(eq(USER_ID), eq(999L), any()))
                    .thenThrow(new BusinessException("滤杯不存在"));

            String body = """
                    {
                        "name": "测试",
                        "sortOrder": 0
                    }""";

            mockMvc.perform(put("/api/v1/drippers/999")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(body))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(500))
                    .andExpect(jsonPath("$.message").value("滤杯不存在"));
        }
    }

    // ==================== 删除 ====================

    @Nested
    @DisplayName("DELETE /api/v1/drippers/{id}")
    class Delete {

        @Test
        @DisplayName("正常删除 → 200")
        void delete_existingId_return200() throws Exception {
            mockMvc.perform(delete("/api/v1/drippers/1"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200));

            verify(dripperService).delete(USER_ID, 1L);
        }

        @Test
        @DisplayName("删除不存在的滤杯 → 500")
        void delete_notFound_return500() throws Exception {
            doThrow(new BusinessException("滤杯不存在"))
                    .when(dripperService).delete(USER_ID, 999L);

            mockMvc.perform(delete("/api/v1/drippers/999"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(500))
                    .andExpect(jsonPath("$.message").value("滤杯不存在"));
        }
    }

    // ==================== 归档 ====================

    @Nested
    @DisplayName("POST /api/v1/drippers/{id}/archive")
    class Archive {

        @Test
        @DisplayName("正常归档 → 200")
        void archive_validId_return200() throws Exception {
            mockMvc.perform(post("/api/v1/drippers/1/archive"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200));

            verify(dripperService).archive(USER_ID, 1L);
        }
    }

    // ==================== 还原 ====================

    @Nested
    @DisplayName("POST /api/v1/drippers/{id}/restore")
    class Restore {

        @Test
        @DisplayName("正常还原 → 200")
        void restore_validId_return200() throws Exception {
            mockMvc.perform(post("/api/v1/drippers/1/restore"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200));

            verify(dripperService).restore(USER_ID, 1L);
        }
    }

    // ==================== 排序 ====================

    @Nested
    @DisplayName("PUT /api/v1/drippers/{id}/sort")
    class Sort {

        @Test
        @DisplayName("正常调整排序 → 200")
        void updateSort_validRequest_return200() throws Exception {
            String body = """
                    {
                        "targetPosition": 2
                    }""";

            mockMvc.perform(put("/api/v1/drippers/1/sort")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(body))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200));

            verify(dripperService).updateSort(eq(USER_ID), eq(1L), any());
        }

        @Test
        @DisplayName("目标位置为负数 → 400")
        void updateSort_negativePosition_return400() throws Exception {
            String body = """
                    {
                        "targetPosition": -1
                    }""";

            mockMvc.perform(put("/api/v1/drippers/1/sort")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(body))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(400))
                    .andExpect(jsonPath("$.message").value("targetPosition: 目标位置不能为负数"));

            verify(dripperService, never()).updateSort(anyLong(), anyLong(), any());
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
