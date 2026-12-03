package com.petmin.learn.market;

import com.petmin.learn.entity.MarcaInicializacion;
import com.petmin.learn.repository.MarcaInicializacionRepository;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.Instant;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Order(30)
@Profile("!migrate-h2")
@ConditionalOnProperty(name = "petmin.catalog.pets.enabled", havingValue = "true")
class PetCareCatalogImporter implements ApplicationRunner {
    static final String VERSION = "pet-care-catalog-v1";
    private final CatalogPublisher publisher;
    private final MarcaInicializacionRepository markers;
    private final BigDecimal price;

    PetCareCatalogImporter(CatalogPublisher publisher, MarcaInicializacionRepository markers,
                          @Value("${petmin.catalog.pets.demo-price}") BigDecimal price) {
        this.publisher = publisher;
        this.markers = markers;
        this.price = price;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) throws IOException {
        if (markers.existsById(VERSION)) {
            return;
        }
        publisher.publish(publisher.definitions("catalog/pet-care-v1.json", VERSION, 1), price,
                "Para niños de 6 a 12 años. Practica cómo alimentar, cuidar y respetar a las mascotas con 150 preguntas y explicaciones.");
        markers.save(new MarcaInicializacion(VERSION, Instant.now()));
    }
}
