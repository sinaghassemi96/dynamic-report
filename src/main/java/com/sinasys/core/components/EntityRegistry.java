package com.sinasys.core.components;

import com.sinasys.core.exceptions.NotSupportedException;
import com.sinasys.sample.dao.models.Customer;
import com.sinasys.sample.dao.models.Invoice;
import com.sinasys.sample.dao.models.Product;
import org.springframework.stereotype.Component;

import java.util.Locale;

@Component
public class EntityRegistry {


    public Class<?> resolve(String rootEntityName) {
        switch (rootEntityName.toLowerCase(Locale.ROOT)) {
            case "invoices" -> {
                return Invoice.class;
            }
            case "customers" -> {
                return Customer.class;
            }
            case "products" -> {
                return Product.class;
            }
            default -> throw new NotSupportedException(rootEntityName);
        }
    }
}
