package nl.odido.ei.fra.v1.service.impl;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.util.List;
import nl.odido.ei.fra.client.NacServiceClient;
import nl.odido.ei.fra.common.repository.FRARepository;
import nl.odido.ei.fra.client.model.request.NacImsiHistoryRequest;
import nl.odido.ei.fra.client.model.response.NacImsiHistory;
import nl.odido.ei.fra.v1.dto.request.FraUsageAndLocationsRequest;
import nl.odido.ei.fra.v1.mapper.FraMapper;
import nl.odido.ei.fra.v1.service.FraUsageAndLocationsService;

@ApplicationScoped
public class FraUsageAndLocationsServiceImpl implements FraUsageAndLocationsService {

  private final NacServiceClient nacClient;
  private final FRARepository fraRepository;
  private final FraMapper fraMapper;

  @Inject
  public FraUsageAndLocationsServiceImpl(
      NacServiceClient nacClient,
      FRARepository fraRepository,
      FraMapper fraMapper) {
    this.nacClient = nacClient;
    this.fraRepository = fraRepository;
    this.fraMapper = fraMapper;
  }

  @Override
  public void gather(FraUsageAndLocationsRequest request, String channel) {
    NacImsiHistoryRequest nacRequest =
        new NacImsiHistoryRequest(request.msisdn(), request.startDate(), request.endDate());
    List<NacImsiHistory> imsiHistories =
        nacClient.findImsiHistory(nacRequest);
    String fraRequestXml = fraMapper.toRequestXml(request, channel, imsiHistories);
    String fraResponseXml = fraRepository.execute(fraRequestXml);
    fraMapper.validateSuccessResponse(fraResponseXml);
  }
}
