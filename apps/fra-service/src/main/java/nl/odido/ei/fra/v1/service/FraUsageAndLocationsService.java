package nl.odido.ei.fra.v1.service;

import nl.odido.ei.fra.v1.dto.request.FraUsageAndLocationsRequest;

public interface FraUsageAndLocationsService {

  void gather(FraUsageAndLocationsRequest request, String channel);
}
