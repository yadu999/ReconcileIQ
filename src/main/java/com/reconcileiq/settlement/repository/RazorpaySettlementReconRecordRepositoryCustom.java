
package com.reconcileiq.settlement.repository;

import com.reconcileiq.settlement.entity.RazorpaySettlementReconRecord;

public interface RazorpaySettlementReconRecordRepositoryCustom {

    void upsert(
            RazorpaySettlementReconRecord record,
            String rawPayloadJson
    );
}
