package nl.odido.ei.fra.v1.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.List;
import nl.odido.ei.errors.runtime.api.BusinessException;
import nl.odido.ei.errors.runtime.api.ErrorCode;
import nl.odido.ei.fra.client.NacClientAdapter;
import nl.odido.ei.fra.common.repository.FRARepository;
import nl.odido.ei.fra.client.model.request.NacImsiHistoryRequest;
import nl.odido.ei.fra.v1.dto.request.FraRequestHeaders;
import nl.odido.ei.fra.v1.dto.request.FraUsageAndLocationsRequest;
import nl.odido.ei.fra.v1.mapper.impl.FraMapperImpl;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class FraUsageAndLocationsServiceImplTest {

  @Test
  void invokesFraWithEmptyImsiListWhenNacReturnsNoRecords() {
    NacClientAdapter nacClient = mock(NacClientAdapter.class);
    FRARepository fraRepository = mock(FRARepository.class);
    when(nacClient.findImsiHistory(any(NacImsiHistoryRequest.class)))
        .thenReturn(List.of());
    when(fraRepository.execute(anyString()))
        .thenReturn("<RETURN_VALUE><resultCode>0</resultCode><resultText>Success</resultText></RETURN_VALUE>");
    FraUsageAndLocationsServiceImpl service =
        new FraUsageAndLocationsServiceImpl(
            nacClient, fraRepository, new FraMapperImpl());

    service.gather(request(), headers());

    ArgumentCaptor<String> xmlCaptor = ArgumentCaptor.forClass(String.class);
    verify(fraRepository).execute(xmlCaptor.capture());
    assertFalse(xmlCaptor.getValue().contains("<IMSIList"));
  }

  @Test
  void doesNotCallFraWhenNacFails() {
    NacClientAdapter nacClient = mock(NacClientAdapter.class);
    FRARepository fraRepository = mock(FRARepository.class);
    when(nacClient.findImsiHistory(any(NacImsiHistoryRequest.class)))
        .thenThrow(new BusinessException(ErrorCode.GATEWAY_TIMEOUT, "NAC timeout"));
    FraUsageAndLocationsServiceImpl service =
        new FraUsageAndLocationsServiceImpl(
            nacClient, fraRepository, new FraMapperImpl());

    assertThrows(BusinessException.class, () -> service.gather(request(), headers()));

    verifyNoInteractions(fraRepository);
  }

  @Test
  void propagatesFraBusinessFailure() {
    NacClientAdapter nacClient = mock(NacClientAdapter.class);
    FRARepository fraRepository = mock(FRARepository.class);
    when(nacClient.findImsiHistory(any(NacImsiHistoryRequest.class)))
        .thenReturn(List.of());
    when(fraRepository.execute(anyString()))
        .thenReturn("<RETURN_VALUE><resultCode>5</resultCode><resultText>Rejected</resultText></RETURN_VALUE>");
    FraUsageAndLocationsServiceImpl service =
        new FraUsageAndLocationsServiceImpl(
            nacClient, fraRepository, new FraMapperImpl());

    BusinessException exception =
        assertThrows(BusinessException.class, () -> service.gather(request(), headers()));

    assertEquals(ErrorCode.BUSINESS_ERROR, exception.getErrorCode());
  }

  private static FraUsageAndLocationsRequest request() {
    return new FraUsageAndLocationsRequest(
        "B123", "+31612345678", "12345", "2026-01-01", "2026-06-30");
  }

  private static FraRequestHeaders headers() {
    return new FraRequestHeaders(
        "correlation",
        "request",
        "transaction",
        "2026-12-09T10:15:30+01:00",
        "2026-12-09T10:15:29+01:00",
        "SUGAR",
        null,
        null,
        null,
        null);
  }
}
