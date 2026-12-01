package com.voltgrid.station.application.tariff;

import com.voltgrid.station.domain.tariff.BillCalculation;
import com.voltgrid.station.domain.tariff.BillLineItem;
import com.voltgrid.station.domain.tariff.BillOutcome;
import com.voltgrid.station.domain.tariff.MeterQuality;
import com.voltgrid.station.domain.tariff.RoundingPolicy;
import com.voltgrid.station.domain.tariff.SessionUsage;
import com.voltgrid.station.domain.tariff.TariffComponent;
import com.voltgrid.station.domain.tariff.TariffComponentType;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Component
public class TariffJsonCodec {

    private static final JsonMapper JSON = JsonMapper.builder().build();

    public String writeComponents(List<TariffComponent> components) {
        ArrayNode array = JSON.createArrayNode();
        for (TariffComponent component : components) {
            ObjectNode node = JSON.createObjectNode();
            node.put("type", component.type().name());
            node.put("unitPriceLkr", component.unitPriceLkr().toPlainString());
            if (component.taxBps() != null) {
                node.put("taxBps", component.taxBps());
            }
            array.add(node);
        }
        return JSON.writeValueAsString(array);
    }

    public List<TariffComponent> readComponents(String jsonText) {
        JsonNode root = JSON.readTree(jsonText);
        List<TariffComponent> components = new ArrayList<>();
        for (JsonNode node : root) {
            Integer taxBps = node.has("taxBps") && !node.get("taxBps").isNull()
                    ? node.get("taxBps").asInt()
                    : null;
            components.add(new TariffComponent(
                    TariffComponentType.valueOf(node.get("type").asString()),
                    new BigDecimal(node.get("unitPriceLkr").asString()),
                    taxBps
            ));
        }
        return List.copyOf(components);
    }

    public String writeUsage(SessionUsage usage) {
        ObjectNode node = JSON.createObjectNode();
        if (usage.energyKwh() != null) {
            node.put("energyKwh", usage.energyKwh().toPlainString());
        } else {
            node.putNull("energyKwh");
        }
        node.put("durationMinutes", usage.durationMinutes().toPlainString());
        node.put("idleMinutes", usage.idleMinutes().toPlainString());
        node.put("sessionCount", usage.sessionCount().toPlainString());
        node.put("meterQuality", usage.meterQuality().name());
        return JSON.writeValueAsString(node);
    }

    public SessionUsage readUsage(String jsonText) {
        JsonNode node = JSON.readTree(jsonText);
        BigDecimal energy = node.has("energyKwh") && !node.get("energyKwh").isNull()
                ? new BigDecimal(node.get("energyKwh").asString())
                : null;
        return new SessionUsage(
                energy,
                new BigDecimal(node.get("durationMinutes").asString()),
                new BigDecimal(node.get("idleMinutes").asString()),
                new BigDecimal(node.get("sessionCount").asString()),
                MeterQuality.valueOf(node.get("meterQuality").asString())
        );
    }

    public String writeBill(BillCalculation bill) {
        ObjectNode node = JSON.createObjectNode();
        node.put("outcome", bill.outcome().name());
        if (bill.reviewReason() != null) {
            node.put("reviewReason", bill.reviewReason());
        } else {
            node.putNull("reviewReason");
        }
        node.put("subtotalLkr", bill.subtotalLkr().toPlainString());
        node.put("taxTotalLkr", bill.taxTotalLkr().toPlainString());
        node.put("totalLkr", bill.totalLkr().toPlainString());
        node.put("roundingPolicy", bill.roundingPolicy().name());
        ArrayNode lines = node.putArray("lineItems");
        for (BillLineItem line : bill.lineItems()) {
            ObjectNode lineNode = lines.addObject();
            lineNode.put("code", line.code());
            lineNode.put("componentType", line.componentType().name());
            lineNode.put("quantity", line.quantity().toPlainString());
            lineNode.put("unitPriceLkr", line.unitPriceLkr().toPlainString());
            lineNode.put("amountLkr", line.amountLkr().toPlainString());
        }
        return JSON.writeValueAsString(node);
    }

    public BillCalculation readBill(String jsonText) {
        JsonNode node = JSON.readTree(jsonText);
        List<BillLineItem> lines = new ArrayList<>();
        for (JsonNode line : node.get("lineItems")) {
            lines.add(new BillLineItem(
                    line.get("code").asString(),
                    TariffComponentType.valueOf(line.get("componentType").asString()),
                    new BigDecimal(line.get("quantity").asString()),
                    new BigDecimal(line.get("unitPriceLkr").asString()),
                    new BigDecimal(line.get("amountLkr").asString())
            ));
        }
        String reviewReason = node.has("reviewReason") && !node.get("reviewReason").isNull()
                ? node.get("reviewReason").asString()
                : null;
        return new BillCalculation(
                BillOutcome.valueOf(node.get("outcome").asString()),
                reviewReason,
                lines,
                new BigDecimal(node.get("subtotalLkr").asString()),
                new BigDecimal(node.get("taxTotalLkr").asString()),
                new BigDecimal(node.get("totalLkr").asString()),
                RoundingPolicy.valueOf(node.get("roundingPolicy").asString())
        );
    }
}
