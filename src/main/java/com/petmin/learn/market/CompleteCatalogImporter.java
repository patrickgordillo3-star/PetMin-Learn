package com.petmin.learn.market;

import com.petmin.learn.entity.MarcaInicializacion;
import com.petmin.learn.repository.MarcaInicializacionRepository;
import com.petmin.learn.store.StorePackage;
import com.petmin.learn.store.StorePackageRepository;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Order(20)
@Profile("!migrate-h2")
@ConditionalOnProperty(name = "petmin.catalog.import-enabled", havingValue = "true")
public class CompleteCatalogImporter implements ApplicationRunner {
    public static final String VERSION = "complete-catalog-v1";

    private final MarcaInicializacionRepository markers;
    private final StorePackageRepository packages;
    private final CatalogPublisher publisher;
    private final String configuredPrice;

    CompleteCatalogImporter(MarcaInicializacionRepository markers, StorePackageRepository packages,
                            CatalogPublisher publisher, @Value("${petmin.catalog.demo-price:}") String configuredPrice) {
        this.markers = markers;
        this.packages = packages;
        this.publisher = publisher;
        this.configuredPrice = configuredPrice;
    }

    List<CatalogPublisher.Entry> definitions() throws IOException {
        return publisher.definitions("catalog/complete-v1.json", VERSION, 11);
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) throws IOException {
        if (markers.existsById(VERSION)) {
            return;
        }
        BigDecimal price = configuredPrice.isBlank() ? previousPrice() : new BigDecimal(configuredPrice);
        if (price.signum() <= 0 || price.scale() > 2) {
            throw new IllegalArgumentException("Precio de referencia inválido.");
        }
        publisher.publish(definitions(), price, null);
        markers.save(new MarcaInicializacion(VERSION, Instant.now()));
    }

    private BigDecimal previousPrice() {
        return packages.findAll().stream()
                .filter(pack -> pack.getCurrency().equals("PEN") && pack.getPrice().signum() > 0)
                .min(Comparator.comparing(StorePackage::getId)).map(StorePackage::getPrice)
                .orElseThrow(() -> new IllegalStateException("Configura PETMIN_CATALOG_DEMO_PRICE para publicar los paquetes de prueba."));
    }
}
