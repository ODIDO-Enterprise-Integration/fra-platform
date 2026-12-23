package nl.odido.ei.fra.v1.mapper.impl;

import static nl.odido.ei.fra.common.constants.CommonConstants.XML_ELEMENT_CASE_ID;
import static nl.odido.ei.fra.common.constants.CommonConstants.XML_ELEMENT_END_DATE;
import static nl.odido.ei.fra.common.constants.CommonConstants.XML_ELEMENT_IMSI;
import static nl.odido.ei.fra.common.constants.CommonConstants.XML_ELEMENT_IMSI_LIST;
import static nl.odido.ei.fra.common.constants.CommonConstants.XML_ELEMENT_START_DATE;

import jakarta.enterprise.context.ApplicationScoped;
import java.io.IOException;
import java.io.StringReader;
import java.util.List;
import java.util.UUID;
import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import nl.odido.ei.errors.runtime.api.BusinessException;
import nl.odido.ei.errors.runtime.api.ErrorCode;
import nl.odido.ei.fra.common.constants.CommonConstants;
import nl.odido.ei.fra.common.util.XmlUtil;
import nl.odido.ei.fra.client.model.response.NacImsiHistory;
import nl.odido.ei.fra.v1.dto.request.FraRequestHeaders;
import nl.odido.ei.fra.v1.dto.request.FraUsageAndLocationsRequest;
import nl.odido.ei.fra.v1.mapper.FraMapper;
import org.apache.commons.lang3.StringUtils;
import org.w3c.dom.Document;
import org.w3c.dom.NodeList;
import org.xml.sax.InputSource;
import org.xml.sax.SAXException;

@ApplicationScoped
public class FraMapperImpl implements FraMapper {

  private static final String DEFAULT_BUSINESS_TEXT = "FRA rejected the request";

  @Override
  public String toRequestXml(
      FraUsageAndLocationsRequest request,
      FraRequestHeaders headers,
      List<NacImsiHistory> imsiHistories) {
    StringBuilder xml = new StringBuilder(512);
    xml.append("<request><input><GDPRDataGather_FRA><header>");
    appendElement(xml, "messageID", UUID.randomUUID().toString().replace("-", ""));
    appendElement(xml, "correlationID", headers.correlationId());
    appendElement(xml, "businessComponent", headers.businessComponent());
    appendElement(xml, "orgTimestamp", headers.orgTimestamp());
    appendElement(xml, "timestamp", headers.timestamp());
    appendOptional(xml, "requestID", headers.requestId());
    appendOptional(xml, "userID", headers.userId());
    appendOptional(xml, "channel", headers.channel());
    appendOptional(xml, "serviceProvider", headers.serviceProvider());
    xml.append("</header><body>");
    appendElement(xml, XML_ELEMENT_CASE_ID, request.caseId());
    for (NacImsiHistory history : imsiHistories) {
      xml.append('<').append(XML_ELEMENT_IMSI_LIST).append('>');
      appendElement(xml, XML_ELEMENT_IMSI, history.imsi());
      appendElement(xml, XML_ELEMENT_START_DATE, history.startDate());
      appendElement(xml, XML_ELEMENT_END_DATE, history.endDate());
      xml.append("</").append(XML_ELEMENT_IMSI_LIST).append('>');
    }
    xml.append("</body></GDPRDataGather_FRA></input></request>");
    return xml.toString();
  }

  @Override
  public void validateSuccessResponse(String responseXml) {
    Document document = parse(responseXml);
    String resultCode = singleElementText(document, CommonConstants.XML_ELEMENT_RESULT_CODE);
    if (StringUtils.isBlank(resultCode)) {
      throw new BusinessException(
          ErrorCode.INTERNAL_ERROR, "FRA database response is missing the result code");
    }

    int code;
    try {
      code = Integer.parseInt(resultCode.trim());
    } catch (NumberFormatException exception) {
      throw new BusinessException(
          ErrorCode.INTERNAL_ERROR, "FRA database returned an invalid result code", exception);
    }

    if (code != CommonConstants.FRA_SUCCESS_RESULT_CODE) {
      String text = singleElementText(document, CommonConstants.XML_ELEMENT_RESULT_TEXT);
      throw new BusinessException(
          ErrorCode.BUSINESS_ERROR, StringUtils.defaultIfBlank(text, DEFAULT_BUSINESS_TEXT));
    }
  }

  private static void appendElement(StringBuilder xml, String name, String value) {
    xml.append('<').append(name).append('>');
    xml.append(XmlUtil.escapeXml(value));
    xml.append("</").append(name).append('>');
  }

  private static void appendOptional(StringBuilder xml, String name, String value) {
    if (StringUtils.isNotBlank(value)) {
      appendElement(xml, name, value);
    }
  }

  private static Document parse(String responseXml) {
    try {
      DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
      factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
      factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
      factory.setFeature("http://xml.org/sax/features/external-general-entities", false);
      factory.setFeature("http://xml.org/sax/features/external-parameter-entities", false);
      factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_DTD, "");
      factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_SCHEMA, "");
      factory.setXIncludeAware(false);
      factory.setExpandEntityReferences(false);
      return factory.newDocumentBuilder().parse(new InputSource(new StringReader(responseXml)));
    } catch (ParserConfigurationException | SAXException | IOException exception) {
      throw new BusinessException(
          ErrorCode.INTERNAL_ERROR, "FRA database returned malformed XML", exception);
    }
  }

  private static String singleElementText(Document document, String name) {
    NodeList elements = document.getElementsByTagName(name);
    return elements.getLength() == 1 ? elements.item(0).getTextContent() : null;
  }
}
