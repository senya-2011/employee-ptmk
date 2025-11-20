package com.ptmk.service;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SchemaService {
    
    @PersistenceContext
    private EntityManager entityManager;

    @Transactional
    public void createTable() {
        String sql = "CREATE TABLE IF NOT EXISTS employees (" +
                "id BIGSERIAL PRIMARY KEY, " +
                "full_name VARCHAR(255) NOT NULL, " +
                "birth_date DATE NOT NULL, " +
                "gender VARCHAR(10) NOT NULL" +
                ")";
        entityManager.createNativeQuery(sql).executeUpdate();
        System.out.println("Table 'employees' created successfully");
    }

    @Transactional
    public void createIndexes() {
        try {
            String index1 = "CREATE INDEX IF NOT EXISTS idx_gender ON employees(gender)";
            entityManager.createNativeQuery(index1).executeUpdate();
            System.out.println("Index 'idx_gender' created successfully");
            
            String index2 = "CREATE INDEX IF NOT EXISTS idx_full_name ON employees(full_name)";
            entityManager.createNativeQuery(index2).executeUpdate();
            System.out.println("Index 'idx_full_name' created successfully");
            
            String index3 = "CREATE INDEX IF NOT EXISTS idx_gender_name ON employees(gender, full_name)";
            entityManager.createNativeQuery(index3).executeUpdate();
            System.out.println("Composite index 'idx_gender_name' created successfully");
        } catch (Exception e) {
            System.err.println("Some indexes may already exist: " + e.getMessage());
        }
    }
}

