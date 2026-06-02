package com.tracking_service;

import com.tracking_service.dto.TrackingStatsResponse;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class TrackingServiceApplicationTests {

	@Test
	void statsResponseStoresCounts() {
		TrackingStatsResponse response = new TrackingStatsResponse(3, 2, 1);

		assertEquals(3, response.getTotal());
		assertEquals(2, response.getDelivered());
		assertEquals(1, response.getFailed());
	}

}
