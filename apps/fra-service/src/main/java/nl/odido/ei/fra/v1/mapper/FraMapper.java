package nl.odido.ei.fra.v1.mapper;

import java.util.List;
import nl.odido.ei.fra.client.model.response.NacImsiHistory;
import nl.odido.ei.fra.v1.dto.request.FraRequestHeaders;
import nl.odido.ei.fra.v1.dto.request.FraUsageAndLocationsRequest;

public interface FraMapper {

  /** Builds the FRA {@code PIC_XML} request; an empty IMSI list adds no {@code IMSIList} element. */
  String toRequestXml(
      FraUsageAndLocationsRequest request,
      FraRequestHeaders headers,
      List<NacImsiHistory> imsiHistories);

  /** Returns normally for FRA result 0; throws a {@code BusinessException} otherwise. */
  void validateSuccessResponse(String responseXml);
}
