package com.tracking_service.dto;

public class TrackingStatsResponse {

    private long total;
    private long delivered;
    private long failed;

    public TrackingStatsResponse(long total, long delivered, long failed) {
        this.total = total;
        this.delivered = delivered;
        this.failed = failed;
    }

    public long getTotal() {
        return total;
    }

    public void setTotal(long total) {
        this.total = total;
    }

    public long getDelivered() {
        return delivered;
    }

    public void setDelivered(long delivered) {
        this.delivered = delivered;
    }

    public long getFailed() {
        return failed;
    }

    public void setFailed(long failed) {
        this.failed = failed;
    }
}
