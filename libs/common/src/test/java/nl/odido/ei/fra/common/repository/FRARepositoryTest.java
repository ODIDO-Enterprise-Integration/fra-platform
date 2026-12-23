package nl.odido.ei.fra.common.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import jakarta.persistence.EntityManager;
import jakarta.persistence.ParameterMode;
import jakarta.persistence.QueryTimeoutException;
import java.io.StringReader;
import java.sql.Clob;
import java.util.List;
import nl.odido.ei.errors.runtime.api.BusinessException;
import nl.odido.ei.errors.runtime.api.ErrorCode;
import nl.odido.ei.fra.common.config.FraDbConfig;
import nl.odido.ei.logging.runtime.handler.LogContext;
import nl.odido.ei.logging.runtime.handler.Logger;
import org.hibernate.LobHelper;
import org.hibernate.Session;
import org.hibernate.procedure.ProcedureCall;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class FRARepositoryTest {

  private static final String DB_FUNCTION = "BENLFR01.PKG_XML_INTERFACE.F_RECEIVE_MESSAGE";

  private EntityManager entityManager;
  private Session session;
  private ProcedureCall procedureCall;
  private LobHelper lobHelper;
  private Logger logger;
  private Clob requestClob;
  private FRARepository repository;

  @BeforeEach
  void setUp() throws Exception {
    entityManager = mock(EntityManager.class);
    session = mock(Session.class);
    procedureCall = mock(ProcedureCall.class);
    lobHelper = mock(LobHelper.class);
    logger = mock(Logger.class);
    requestClob = mock(Clob.class);

    FraDbConfig config = mock(FraDbConfig.class);
    when(config.dbFunction()).thenReturn(DB_FUNCTION);
    when(config.dbFunctionTimeoutSeconds()).thenReturn(180);
    when(entityManager.unwrap(Session.class)).thenReturn(session);
    when(session.createStoredProcedureCall(DB_FUNCTION)).thenReturn(procedureCall);
    when(session.getLobHelper()).thenReturn(lobHelper);
    when(lobHelper.createClob(anyString())).thenReturn(requestClob);

    repository = new FRARepository(entityManager, logger, config);
  }

  @Test
  void executeCallsConfiguredFunctionOnceWithXmlClobAndDoesNotLogPayload() throws Exception {
    String request = "<request><caseID>private-case</caseID></request>";
    String response = "<response><resultCode>0</resultCode></response>";
    Clob responseClob = mock(Clob.class);
    when(responseClob.getCharacterStream()).thenReturn(new StringReader(response));
    when(procedureCall.getSingleResult()).thenReturn(responseClob);

    assertEquals(response, repository.execute(request));

    verify(procedureCall).setTimeout(180);
    verify(procedureCall).markAsFunctionCall(Clob.class);
    verify(procedureCall).registerParameter("PIC_XML", Clob.class, ParameterMode.IN);
    verify(procedureCall).setParameter("PIC_XML", requestClob);
    verify(procedureCall, times(1)).getSingleResult();
    verify(procedureCall).close();
    verify(requestClob).free();
    verify(responseClob).free();

    ArgumentCaptor<LogContext> contexts = ArgumentCaptor.forClass(LogContext.class);
    verify(logger, times(2)).info(anyString(), contexts.capture());
    List<LogContext> logs = contexts.getAllValues();
    assertEquals("OUTBOUND", logs.get(0).fields().get("event"));
    assertEquals(request.length(), logs.get(0).fields().get("requestLength"));
    assertEquals("INBOUND", logs.get(1).fields().get("event"));
    assertFalse(logs.toString().contains("private-case"));
  }

  @Test
  void executeMapsDatabaseTimeoutAndDoesNotRetry() throws Exception {
    when(procedureCall.getSingleResult()).thenThrow(new QueryTimeoutException("timeout"));

    BusinessException exception =
        assertThrows(BusinessException.class, () -> repository.execute("<request/>"));

    assertEquals(ErrorCode.GATEWAY_TIMEOUT, exception.getErrorCode());
    verify(procedureCall, times(1)).getSingleResult();
    verify(procedureCall).close();
    verify(requestClob).free();
  }

  @Test
  void executeMapsBlankDatabaseResponseToInternalError() throws Exception {
    when(procedureCall.getSingleResult()).thenReturn("");

    BusinessException exception =
        assertThrows(BusinessException.class, () -> repository.execute("<request/>"));

    assertEquals(ErrorCode.INTERNAL_ERROR, exception.getErrorCode());
    verify(procedureCall, times(1)).getSingleResult();
  }
}
