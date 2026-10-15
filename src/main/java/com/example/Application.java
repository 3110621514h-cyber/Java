package com.example;

import com.example.entity.ProductTrace;
import com.example.mapper.BusinessMapper;
import org.glassfish.grizzly.http.server.HttpServer;
import org.glassfish.jersey.grizzly2.httpserver.GrizzlyHttpServerFactory;
import org.glassfish.jersey.server.ResourceConfig;

import java.net.URI;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/** 启动查询接口：访问 http://localhost:8080/api/users。 */
public final class Application {
    private static final URI BASE_URI = URI.create("http://localhost:8080/api/");

    private Application() {
    }

    public static void main(String[] args) throws Exception {
        ResourceConfig config = new ResourceConfig().register(HelloResource.class);
        HttpServer server = GrizzlyHttpServerFactory.createHttpServer(BASE_URI, config);
        System.out.println("Query API started at " + BASE_URI);
        System.out.println("Press Ctrl+C to stop.");
        printTraceReport();
        Thread.currentThread().join();
        server.shutdownNow();
    }

    /** 启动后把商品、供应商两条查询链路打印成中文，运行窗口可直接看到查询结果。 */
    private static void printTraceReport() {
        try (var session = MyBatisSessionFactory.get().openSession()) {
            BusinessMapper mapper = session.getMapper(BusinessMapper.class);

            System.out.println();
            System.out.println("========== 商品视角：哪个客户购买、哪个供应商提供、哪个供应商提供售后 ==========");
            for (ProductTrace row : mapper.findProductTrace(null)) {
                StringBuilder line = new StringBuilder()
                        .append(row.getProductName())
                        .append("：由 ").append(nullSafe(row.getSupplierName(), "未知供应商")).append(" 提供");
                if (row.getCustomerName() != null) {
                    line.append("，客户 ").append(row.getCustomerName())
                            .append(" 购买（数量 ").append(row.getQuantity() == null ? 0 : row.getQuantity()).append("）");
                } else {
                    line.append("，暂无客户购买");
                }
                if (row.getServiceSupplierName() != null) {
                    line.append("，售后服务由 ").append(row.getServiceSupplierName())
                            .append(" 提供（状态 ").append(nullSafe(row.getAfterSalesStatus(), "-")).append("）");
                } else {
                    line.append("，暂无售后记录");
                }
                System.out.println(line);
            }

            System.out.println();
            System.out.println("========== 供应商视角：提供哪些商品、被哪个客户购买、提供哪些售后 ==========");
            Map<String, List<ProductTrace>> bySupplier = mapper.findSupplierTrace(null).stream()
                    .collect(Collectors.groupingBy(
                            r -> nullSafe(r.getSupplierName(), "未知供应商"),
                            LinkedHashMap::new, Collectors.toList()));
            for (Map.Entry<String, List<ProductTrace>> entry : bySupplier.entrySet()) {
                List<ProductTrace> rows = entry.getValue();
                String products = rows.stream()
                        .map(ProductTrace::getProductName).distinct().collect(Collectors.joining("、"));
                String customers = rows.stream()
                        .map(ProductTrace::getCustomerName).filter(Objects::nonNull)
                        .distinct().collect(Collectors.joining("、"));
                StringBuilder line = new StringBuilder()
                        .append(entry.getKey()).append(" 供应 ").append(products);
                if (customers.isEmpty()) {
                    line.append("，暂无客户购买");
                } else {
                    line.append("，购买客户：").append(customers);
                }
                String afterSales = rows.stream()
                        .filter(r -> r.getServiceSupplierName() != null)
                        .map(r -> r.getProductName() + " 由 " + r.getServiceSupplierName()
                                + " 售后（状态 " + nullSafe(r.getAfterSalesStatus(), "-") + "）")
                        .collect(Collectors.joining("；"));
                if (!afterSales.isEmpty()) {
                    line.append("；售后信息：").append(afterSales);
                }
                System.out.println(line);
            }
            System.out.println();
        }
    }

    private static String nullSafe(String value, String fallback) {
        return value == null ? fallback : value;
    }
}
