package com.ptmk.service;

import com.ptmk.exception.EmployeeServiceException;
import com.ptmk.model.Employee;
import com.ptmk.model.Gender;
import com.ptmk.repository.EmployeeRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.postgresql.PGConnection;
import org.postgresql.copy.CopyManager;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.sql.DataSource;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.util.List;

@Service
public class EmployeeService {
    private final EmployeeRepository repository;
    
    @PersistenceContext
    private EntityManager entityManager;
    
    @Autowired
    private DataSource dataSource;

    public EmployeeService(EmployeeRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public Employee save(Employee employee) {
        try {
            return repository.save(employee);
        } catch (Exception e) {
            throw new EmployeeServiceException("Failed to save employee: " + e.getMessage(), e);
        }
    }

    @Transactional
    public void batchSave(List<Employee> employees) {
        batchSave(employees, null);
    }

    public void batchSave(List<Employee> employees, ProgressCallback progressCallback) {
        if (employees == null || employees.isEmpty()) {
            return;
        }
        
        if (employees.size() > 10000) {
            batchSaveWithCopy(employees, progressCallback);
        } else {
            batchSaveWithInsertTransactional(employees, progressCallback);
        }
    }
    
    @Transactional
    private void batchSaveWithInsertTransactional(List<Employee> employees, ProgressCallback progressCallback) {
        batchSaveWithInsert(employees, progressCallback);
    }

    private void batchSaveWithCopy(List<Employee> employees, ProgressCallback progressCallback) {
        try (Connection connection = dataSource.getConnection()) {
            connection.setAutoCommit(false);
            PGConnection pgConnection = connection.unwrap(PGConnection.class);
            CopyManager copyManager = pgConnection.getCopyAPI();

            int batchSize = 50000;
            int totalBatches = (employees.size() + batchSize - 1) / batchSize;
            
            StringBuilder csvData = new StringBuilder();
            int processed = 0;
            
            try {
                for (int i = 0; i < employees.size(); i++) {
                    Employee emp = employees.get(i);
                    
                    String fullName = escapeCsv(emp.getFullName());
                    String birthDate = emp.getBirthDate().toString();
                    String gender = emp.getGender().toString();
                    
                    csvData.append(fullName).append(",")
                           .append(birthDate).append(",")
                           .append(gender).append("\n");
                    
                    if ((i + 1) % batchSize == 0 || i == employees.size() - 1) {
                        String copySql = "COPY employees (full_name, birth_date, gender) FROM STDIN WITH (FORMAT csv)";
                        byte[] data = csvData.toString().getBytes(StandardCharsets.UTF_8);
                        
                        try (ByteArrayInputStream inputStream = new ByteArrayInputStream(data)) {
                            copyManager.copyIn(copySql, inputStream);
                        }
                        
                        csvData.setLength(0); 
                        processed = i + 1;
                        
                        if (progressCallback != null) {
                            int currentBatch = (i + 1) / batchSize;
                            if ((i + 1) % batchSize == 0) {
                                progressCallback.onProgress(currentBatch, totalBatches, processed, employees.size());
                            } else {
                                progressCallback.onProgress(currentBatch + 1, totalBatches, processed, employees.size());
                            }
                        }
                    }
                }
                connection.commit();
            } catch (Exception e) {
                connection.rollback();
                throw e;
            }
        } catch (Exception e) {
            throw new EmployeeServiceException("Failed to batch save employees with COPY: " + e.getMessage(), e);
        }
    }

    private void batchSaveWithInsert(List<Employee> employees, ProgressCallback progressCallback) {
        try {
            int batchSize = 5000;
            int totalBatches = (employees.size() + batchSize - 1) / batchSize;
            
            for (int i = 0; i < employees.size(); i++) {
                Employee employee = employees.get(i);
                entityManager.persist(employee);
                
                if ((i + 1) % batchSize == 0 || i == employees.size() - 1) {
                    entityManager.flush();
                    entityManager.clear();
                    
                    if (progressCallback != null) {
                        int currentBatch = (i + 1) / batchSize;
                        if ((i + 1) % batchSize == 0) {
                            progressCallback.onProgress(currentBatch, totalBatches, i + 1, employees.size());
                        } else {
                            progressCallback.onProgress(currentBatch + 1, totalBatches, i + 1, employees.size());
                        }
                    }
                }
            }
        } catch (Exception e) {
            throw new EmployeeServiceException("Failed to batch save employees: " + e.getMessage(), e);
        }
    }

    private String escapeCsv(String value) {
        if (value == null) {
            return "";
        }

        if (value.contains(",") || value.contains("\"") || value.contains("\n")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }

    @FunctionalInterface
    public interface ProgressCallback {
        void onProgress(int currentBatch, int totalBatches, int processed, int total);
    }

    public List<Employee> findAllUniqueSortedByName() {
        try {
            return repository.findAllUniqueSortedByName();
        } catch (Exception e) {
            throw new EmployeeServiceException("Failed to find all employees: " + e.getMessage(), e);
        }
    }

    public List<Employee> findMaleWithLastNameStartingWithF() {
        try {
            return repository.findByGenderAndFullNameStartingWith(Gender.Male, "F");
        } catch (Exception e) {
            throw new EmployeeServiceException("Failed to find employees: " + e.getMessage(), e);
        }
    }

    public long count() {
        try {
            return repository.count();
        } catch (Exception e) {
            throw new EmployeeServiceException("Failed to count employees: " + e.getMessage(), e);
        }
    }

    @Transactional
    public void deleteAll() {
        try {
            repository.deleteAll();
        } catch (Exception e) {
            throw new EmployeeServiceException("Failed to delete all employees: " + e.getMessage(), e);
        }
    }
}
