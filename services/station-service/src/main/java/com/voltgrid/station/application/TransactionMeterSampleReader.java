package com.voltgrid.station.application;

import com.voltgrid.station.domain.TransactionMeterSample;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface TransactionMeterSampleReader {

    List<TransactionMeterSample> findByTransaction(
            String stationId,
            String transactionId
    );

    default List<TransactionMeterSample> findByTransaction(
            String stationId,
            String transactionId,
            Pageable pageable
    ) {
        List<TransactionMeterSample> all = findByTransaction(stationId, transactionId);
        if (pageable == null || pageable.isUnpaged()) {
            return all;
        }
        int from = (int) Math.min(pageable.getOffset(), all.size());
        int to = (int) Math.min(from + (long) pageable.getPageSize(), all.size());
        return all.subList(from, to);
    }
}