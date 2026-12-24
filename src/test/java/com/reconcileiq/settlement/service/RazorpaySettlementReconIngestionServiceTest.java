
package com.reconcileiq.settlement.service;

import com.reconcileiq.reconciliation.entity.ReconciliationRun;
import com.reconcileiq.reconciliation.service.ReconciliationRunLifecycleService;
import com.reconcileiq.settlement.client.RazorpayClient;
import com.reconcileiq.settlement.dto.RazorpaySettlementReconCollectionResponse;
import com.reconcileiq.settlement.dto.RazorpaySettlementReconItem;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RazorpaySettlementReconIngestionServiceTest {

    @Mock
    private RazorpayClient razorpayClient;

    @Mock
    private RazorpaySettlementReconPageWriter pageWriter;

    @Mock
    private ReconciliationRunLifecycleService lifecycleService;

    @InjectMocks
    private RazorpaySettlementReconIngestionService ingestionService;

    private UUID businessAccountId;
    private UUID runId;
    private ReconciliationRun run;

    @BeforeEach
    void setUp() {
        businessAccountId = UUID.randomUUID();
        runId = UUID.randomUUID();

        run = mock(ReconciliationRun.class);
        when(run.getId()).thenReturn(runId);

        when(lifecycleService.startSettlementReconImport(
                businessAccountId, 2026, 12, null))
                .thenReturn(run);
    }

    @Test
    void shouldCompleteSuccessfulSinglePageImport() {
        when(lifecycleService.completeImport(businessAccountId, runId))
                .thenReturn(run);

        var items = List.of(mock(RazorpaySettlementReconItem.class));
        mockResponse(items, false);

        ReconciliationRun result =
                ingestionService.importSettlementRecon(
                        businessAccountId, 2026, 12, null);

        assertSame(run, result);

        verify(pageWriter).writePage(businessAccountId, runId, items);
        verify(lifecycleService).completeImport(businessAccountId, runId);
        verify(lifecycleService, never())
                .failImport(any(), any(), any());
    }

    @Test
    void shouldFetchAndPersistMultiplePages() {
        when(lifecycleService.completeImport(businessAccountId, runId))
                .thenReturn(run);

        List<RazorpaySettlementReconItem> firstPage =
                new ArrayList<>();

        for (int i = 0; i < 1000; i++) {
            firstPage.add(mock(RazorpaySettlementReconItem.class));
        }

        List<RazorpaySettlementReconItem> secondPage =
                List.of(mock(RazorpaySettlementReconItem.class));

        when(razorpayClient.fetchSettlementRecon(
                2026, 12, null, 1000, 0))
                .thenReturn(response(firstPage, true));

        when(razorpayClient.fetchSettlementRecon(
                2026, 12, null, 1000, 1000))
                .thenReturn(response(secondPage, false));

        ReconciliationRun result =
                ingestionService.importSettlementRecon(
                        businessAccountId, 2026, 12, null);

        assertSame(run, result);

        verify(pageWriter).writePage(
                businessAccountId, runId, firstPage);

        verify(pageWriter).writePage(
                businessAccountId, runId, secondPage);

        verify(razorpayClient, times(2))
                .fetchSettlementRecon(
                        eq(2026),
                        eq(12),
                        isNull(),
                        eq(1000),
                        anyInt());

        verify(lifecycleService).completeImport(businessAccountId, runId);
    }

    @Test
    void shouldCompleteImportWhenProviderReturnsEmptyPage() {
        when(lifecycleService.completeImport(businessAccountId, runId))
                .thenReturn(run);

        mockResponse(List.of(), false);

        ReconciliationRun result =
                ingestionService.importSettlementRecon(
                        businessAccountId, 2026, 12, null);

        assertSame(run, result);

        verifyNoInteractions(pageWriter);
        verify(lifecycleService).completeImport(businessAccountId, runId);
    }

    @Test
    void shouldFailRunWhenProviderIndicatesMoreButReturnsEmptyPage() {
        mockResponse(List.of(), true);

        IllegalStateException exception = assertThrows(
                IllegalStateException.class,
                () -> ingestionService.importSettlementRecon(
                        businessAccountId, 2026, 12, null));

        assertTrue(exception.getMessage().contains("import failed"));

        verify(lifecycleService).failImport(
                eq(businessAccountId),
                eq(runId),
                any(IllegalStateException.class));

        verify(lifecycleService, never())
                .completeImport(any(), any());
    }

    @Test
    void shouldFailRunWhenProviderReturnsShortPageWithHasMoreTrue() {
        mockResponse(
                List.of(mock(RazorpaySettlementReconItem.class)),
                true);

        assertThrows(
                IllegalStateException.class,
                () -> ingestionService.importSettlementRecon(
                        businessAccountId, 2026, 12, null));

        verify(pageWriter).writePage(
                eq(businessAccountId),
                eq(runId),
                anyList());

        verify(lifecycleService).failImport(
                eq(businessAccountId),
                eq(runId),
                any(IllegalStateException.class));

        verify(lifecycleService, never())
                .completeImport(any(), any());
    }

    @Test
    void shouldFailRunWhenProviderRequestThrowsException() {
        when(razorpayClient.fetchSettlementRecon(
                2026, 12, null, 1000, 0))
                .thenThrow(new IllegalStateException("Provider unavailable"));

        assertThrows(
                IllegalStateException.class,
                () -> ingestionService.importSettlementRecon(
                        businessAccountId, 2026, 12, null));

        verifyNoInteractions(pageWriter);

        verify(lifecycleService).failImport(
                eq(businessAccountId),
                eq(runId),
                any(IllegalStateException.class));

        verify(lifecycleService, never())
                .completeImport(any(), any());
    }

    @Test
    void shouldFailRunWhenProviderReturnsMoreThanRequested() {
        List<RazorpaySettlementReconItem> items =
                new ArrayList<>();

        for (int i = 0; i < 1001; i++) {
            items.add(mock(RazorpaySettlementReconItem.class));
        }

        mockResponse(items, false);

        assertThrows(
                IllegalStateException.class,
                () -> ingestionService.importSettlementRecon(
                        businessAccountId, 2026, 12, null));

        verifyNoInteractions(pageWriter);

        verify(lifecycleService).failImport(
                eq(businessAccountId),
                eq(runId),
                any(IllegalStateException.class));

        verify(lifecycleService, never())
                .completeImport(any(), any());
    }

    @Test
    void shouldFailRunWhenProviderReturnsNullResponse() {
        when(razorpayClient.fetchSettlementRecon(
                2026, 12, null, 1000, 0))
                .thenReturn(null);

        assertThrows(
                IllegalStateException.class,
                () -> ingestionService.importSettlementRecon(
                        businessAccountId, 2026, 12, null));

        verifyNoInteractions(pageWriter);

        verify(lifecycleService).failImport(
                eq(businessAccountId),
                eq(runId),
                any(IllegalStateException.class));

        verify(lifecycleService, never())
                .completeImport(any(), any());
    }

    @Test
    void shouldFailRunWhenProviderReturnsNullItemsCollection() {
        var response = new RazorpaySettlementReconCollectionResponse();
        response.setEntity("collection");
        response.setCount(0);
        response.setItems(null);

        when(razorpayClient.fetchSettlementRecon(
                2026, 12, null, 1000, 0))
                .thenReturn(response);

        assertThrows(
                IllegalStateException.class,
                () -> ingestionService.importSettlementRecon(
                        businessAccountId, 2026, 12, null));

        verifyNoInteractions(pageWriter);

        verify(lifecycleService).failImport(
                eq(businessAccountId),
                eq(runId),
                any(IllegalStateException.class));

        verify(lifecycleService, never())
                .completeImport(any(), any());
    }

    @Test
    void shouldFailRunWhenProviderReturnsNullRecord() {
        List<RazorpaySettlementReconItem> items =
                new ArrayList<>();
        items.add(null);

        mockResponse(items, false);

        assertThrows(
                IllegalStateException.class,
                () -> ingestionService.importSettlementRecon(
                        businessAccountId, 2026, 12, null));

        verifyNoInteractions(pageWriter);

        verify(lifecycleService).failImport(
                eq(businessAccountId),
                eq(runId),
                any(IllegalStateException.class));

        verify(lifecycleService, never())
                .completeImport(any(), any());
    }

    @Test
    void shouldFailWhenProviderOmitsCount() {
        var response = response(
                List.of(mock(RazorpaySettlementReconItem.class)),
                false);

        response.setCount(null);

        when(razorpayClient.fetchSettlementRecon(
                2026, 12, null, 1000, 0))
                .thenReturn(response);

        assertThrows(
                IllegalStateException.class,
                () -> ingestionService.importSettlementRecon(
                        businessAccountId, 2026, 12, null));

        verifyNoInteractions(pageWriter);

        verify(lifecycleService).failImport(
                eq(businessAccountId),
                eq(runId),
                any(IllegalStateException.class));

        verify(lifecycleService, never())
                .completeImport(any(), any());
    }

    @Test
    void shouldFailWhenProviderReturnsNegativeCount() {
        var response = response(
                List.of(mock(RazorpaySettlementReconItem.class)),
                false);

        response.setCount(-1);

        when(razorpayClient.fetchSettlementRecon(
                2026, 12, null, 1000, 0))
                .thenReturn(response);

        assertThrows(
                IllegalStateException.class,
                () -> ingestionService.importSettlementRecon(
                        businessAccountId, 2026, 12, null));

        verifyNoInteractions(pageWriter);

        verify(lifecycleService).failImport(
                eq(businessAccountId),
                eq(runId),
                any(IllegalStateException.class));

        verify(lifecycleService, never())
                .completeImport(any(), any());
    }

    @Test
    void shouldFailWhenCountDoesNotMatchItemsSize() {
        var response = response(
                List.of(mock(RazorpaySettlementReconItem.class)),
                false);

        response.setCount(2);

        when(razorpayClient.fetchSettlementRecon(
                2026, 12, null, 1000, 0))
                .thenReturn(response);

        assertThrows(
                IllegalStateException.class,
                () -> ingestionService.importSettlementRecon(
                        businessAccountId, 2026, 12, null));

        verifyNoInteractions(pageWriter);

        verify(lifecycleService).failImport(
                eq(businessAccountId),
                eq(runId),
                any(IllegalStateException.class));

        verify(lifecycleService, never())
                .completeImport(any(), any());
    }

    @Test
    void shouldFailWhenProviderReturnsUnexpectedEntity() {
        var response = response(
                List.of(mock(RazorpaySettlementReconItem.class)),
                false);

        response.setEntity("unexpected");

        when(razorpayClient.fetchSettlementRecon(
                2026, 12, null, 1000, 0))
                .thenReturn(response);

        assertThrows(
                IllegalStateException.class,
                () -> ingestionService.importSettlementRecon(
                        businessAccountId, 2026, 12, null));

        verifyNoInteractions(pageWriter);

        verify(lifecycleService).failImport(
                eq(businessAccountId),
                eq(runId),
                any(IllegalStateException.class));

        verify(lifecycleService, never())
                .completeImport(any(), any());
    }

    private void mockResponse(
            List<RazorpaySettlementReconItem> items,
            Boolean hasMore) {

        when(razorpayClient.fetchSettlementRecon(
                2026, 12, null, 1000, 0))
                .thenReturn(response(items, hasMore));
    }

    private RazorpaySettlementReconCollectionResponse response(
            List<RazorpaySettlementReconItem> items,
            Boolean hasMore) {

        var response = new RazorpaySettlementReconCollectionResponse();
        response.setEntity("collection");
        response.setCount(items.size());
        response.setItems(items);
        response.setHasMore(hasMore);
        return response;
    }
}
