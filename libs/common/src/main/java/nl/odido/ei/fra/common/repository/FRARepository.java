package nl.odido.ei.fra.common.repository;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.persistence.ParameterMode;
import jakarta.persistence.PersistenceException;
import jakarta.persistence.QueryTimeoutException;
import jakarta.transaction.Transactional;
import java.io.IOException;
import java.io.Reader;
import java.sql.Clob;
import java.sql.SQLException;
import java.sql.SQLTimeoutException;
import nl.odido.ei.errors.runtime.api.BusinessException;
import nl.odido.ei.errors.runtime.api.ErrorCode;
import nl.odido.ei.fra.common.config.FraDbConfig;
import nl.odido.ei.fra.common.constants.CommonConstants;
import nl.odido.ei.logging.runtime.handler.LogContext;
import nl.odido.ei.logging.runtime.handler.Logger;
import org.hibernate.Session;
import org.hibernate.procedure.ProcedureCall;

@ApplicationScoped
public class FRARepository {

  private final EntityManager entityManager;
  private final Logger logger;
  private final String dbFunctionName;
  private final int timeoutSeconds;

  @Inject
  public FRARepository(EntityManager entityManager, Logger logger, FraDbConfig fraDbConfig) {
    this.entityManager = entityManager;
    this.logger = logger;
    this.dbFunctionName = fraDbConfig.dbFunction();
    this.timeoutSeconds = Math.max(0, fraDbConfig.dbFunctionTimeoutSeconds());
  }

  /**
   * Calls the FRA stored function once with an XML CLOB. This operation starts a data-gathering
   * run and must not be retried automatically.
   */
  @Transactional(Transactional.TxType.SUPPORTS)
  public String execute(String xmlRequest) {
    Clob requestClob = null;
    try {
      logInvocationStarted(xmlRequest);

      Session session = entityManager.unwrap(Session.class);
      String responseXml;
      try (ProcedureCall call = session.createStoredProcedureCall(dbFunctionName)) {
        if (timeoutSeconds > 0) {
          call.setTimeout(timeoutSeconds);
        }
        call.markAsFunctionCall(Clob.class);
        requestClob = session.getLobHelper().createClob(xmlRequest);
        call.registerParameter(
            CommonConstants.FRA_DB_REQUEST_PARAMETER, Clob.class, ParameterMode.IN);
        call.setParameter(CommonConstants.FRA_DB_REQUEST_PARAMETER, requestClob);
        responseXml = toResponseXml(call.getSingleResult());
      }

      if (responseXml.isBlank()) {
        throw new BusinessException(
            ErrorCode.INTERNAL_ERROR,
            "FRA stored function returned a blank response for function=" + dbFunctionName);
      }

      logger.info(
          "FRA database stored function invocation completed",
          LogContext.builder()
              .field(CommonConstants.LOG_FIELD_EVENT, CommonConstants.LOG_EVENT_INBOUND)
              .field("function", dbFunctionName)
              .field("responseLength", responseXml.length())
              .build());
      return responseXml;
    } catch (QueryTimeoutException exception) {
      throw gatewayTimeout(exception);
    } catch (PersistenceException exception) {
      if (containsCause(exception, SQLTimeoutException.class)) {
        throw gatewayTimeout(exception);
      }
      throw internalError("FRA database persistence failure", exception);
    } catch (SQLTimeoutException exception) {
      throw gatewayTimeout(exception);
    } catch (SQLException | IOException exception) {
      throw internalError("FRA database CLOB failure", exception);
    } finally {
      freeClob(requestClob, "request");
    }
  }

  private void logInvocationStarted(String xmlRequest) {
    logger.info(
        "FRA database stored function invocation started",
        LogContext.builder()
            .field(CommonConstants.LOG_FIELD_EVENT, CommonConstants.LOG_EVENT_OUTBOUND)
            .field("function", dbFunctionName)
            .field("timeoutSeconds", timeoutSeconds)
            .field("requestLength", xmlRequest == null ? 0 : xmlRequest.length())
            .build());
  }

  private String toResponseXml(Object rawResult) throws SQLException, IOException {
    if (rawResult == null) {
      return "";
    }
    if (rawResult instanceof String value) {
      return value;
    }
    if (rawResult instanceof Clob clob) {
      try {
        return readClob(clob);
      } finally {
        freeClob(clob, "response");
      }
    }
    return rawResult.toString();
  }

  private static String readClob(Clob clob) throws SQLException, IOException {
    StringBuilder response = new StringBuilder();
    char[] buffer = new char[4096];
    try (Reader reader = clob.getCharacterStream()) {
      int read;
      while ((read = reader.read(buffer)) != -1) {
        response.append(buffer, 0, read);
      }
    }
    return response.toString();
  }

  private void freeClob(Clob clob, String direction) {
    if (clob != null) {
      try {
        clob.free();
      } catch (SQLException exception) {
        logger.warn(
            "Unable to release FRA database " + direction + " CLOB: " + exception.getMessage());
      }
    }
  }

  private static boolean containsCause(
      Throwable throwable, Class<? extends Throwable> causeType) {
    for (Throwable current = throwable; current != null; current = current.getCause()) {
      if (causeType.isInstance(current)) {
        return true;
      }
    }
    return false;
  }

  private BusinessException gatewayTimeout(Throwable cause) {
    return new BusinessException(
        ErrorCode.GATEWAY_TIMEOUT,
        "FRA stored function timeout for function=" + dbFunctionName,
        cause);
  }

  private BusinessException internalError(String message, Throwable cause) {
    return new BusinessException(
        ErrorCode.INTERNAL_ERROR, message + " for function=" + dbFunctionName, cause);
  }
}
