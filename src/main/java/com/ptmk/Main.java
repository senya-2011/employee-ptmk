package com.ptmk;

import com.ptmk.model.Employee;
import com.ptmk.model.Gender;
import com.ptmk.service.EmployeeService;
import com.ptmk.service.SchemaService;
import com.ptmk.util.DataGenerator;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

@SpringBootApplication
public class Main {
    public static void main(String[] args) {
        SpringApplication app = new SpringApplication(Main.class);
        app.setWebApplicationType(org.springframework.boot.WebApplicationType.NONE);
        app.run(args);
    }

    @Bean
    public CommandLineRunner commandLineRunner(EmployeeService employeeService, SchemaService schemaService) {
        return args -> {
            if (args.length == 0) {
                printUsage();
                return;
            }

            String mode = args[0];
            
            switch (mode) {
                case "1":
                    handleMode1(schemaService);
                    break;
                case "2":
                    handleMode2(args, employeeService);
                    break;
                case "3":
                    handleMode3(employeeService);
                    break;
                case "4":
                    handleMode4(employeeService);
                    break;
                case "5":
                    handleMode5(employeeService);
                    break;
                case "6":
                    handleMode6(schemaService, employeeService);
                    break;
                default:
                    System.out.println("Unknown mode: " + mode);
                    printUsage();
            }
        };
    }

    private void handleMode1(SchemaService schemaService) {
        System.out.println("Mode 1: Creating table...");
        schemaService.createTable();
        System.out.println("Table creation completed.");
    }

    private void handleMode2(String[] args, EmployeeService employeeService) {
        if (args.length < 4) {
            System.err.println("Error: Mode 2 requires 3 arguments: <full_name> <birth_date> <gender>");
            System.err.println("Example: java -jar ptmk.jar 2 \"Ivanov Petr Sergeevich\" 2009-07-12 Male");
            return;
        }

        System.out.println("Mode 2: Creating employee record...");
        
        String fullName = args[1];
        String birthDateStr = args[2];
        String genderStr = args[3];

        try {
            LocalDate birthDate = LocalDate.parse(birthDateStr, DateTimeFormatter.ISO_DATE);
            Gender gender = Gender.valueOf(genderStr);
            
            Employee employee = new Employee(null, fullName, birthDate, gender);
            Employee saved = employeeService.save(employee);
            
            System.out.println("Employee created successfully:");
            System.out.println("  ID: " + saved.getId());
            System.out.println("  Full Name: " + saved.getFullName());
            System.out.println("  Birth Date: " + saved.getBirthDate());
            System.out.println("  Gender: " + saved.getGender());
            System.out.println("  Age: " + saved.calculateAge() + " years");
        } catch (Exception e) {
            System.err.println("Error creating employee: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private void handleMode3(EmployeeService employeeService) {
        System.out.println("Mode 3: Displaying all records...");
        
        try {
            List<Employee> employees = employeeService.findAllUniqueSortedByName();
            
            System.out.println("\nTotal unique records: " + employees.size());
            System.out.println("=".repeat(100));
            System.out.printf("%-5s | %-40s | %-12s | %-8s | %-5s%n", 
                "ID", "Full Name", "Birth Date", "Gender", "Age");
            System.out.println("=".repeat(100));
            
            for (Employee emp : employees) {
                System.out.printf("%-5d | %-40s | %-12s | %-8s | %-5d%n",
                    emp.getId(),
                    emp.getFullName(),
                    emp.getBirthDate(),
                    emp.getGender(),
                    emp.calculateAge());
            }
            
            System.out.println("=".repeat(100));
        } catch (Exception e) {
            System.err.println("Error displaying records: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private void handleMode4(EmployeeService employeeService) {
        System.out.println("Mode 4: Auto-filling data...");
        
        try {
            System.out.println("Generating 1,000,000 employees...");
            long genStartTime = System.currentTimeMillis();
            
            List<Employee> employees = DataGenerator.generateEmployees(1_000_000);
            long genEndTime = System.currentTimeMillis();
            System.out.println("Generated " + employees.size() + " employees in memory (" + 
                             (genEndTime - genStartTime) + " ms)");
            
            System.out.println("Saving to database...");
            long saveStartTime = System.currentTimeMillis();
            employeeService.batchSave(employees, (currentBatch, totalBatches, processed, total) -> {
                double percent = (processed * 100.0) / total;
                long elapsed = System.currentTimeMillis() - saveStartTime;
                double recordsPerSec = processed > 0 ? (processed * 1000.0) / elapsed : 0;
                System.out.printf("\rProgress: Batch %d/%d (%.1f%%) - %d/%d records [%.0f records/sec]", 
                    currentBatch, totalBatches, percent, processed, total, recordsPerSec);
                System.out.flush();
            });
            System.out.println(); 
            long saveEndTime = System.currentTimeMillis();
            double recordsPerSec = (1_000_000.0 * 1000) / (saveEndTime - saveStartTime);
            System.out.println("Saved 1,000,000 employees in " + (saveEndTime - saveStartTime) + " ms (" + 
                             String.format("%.0f", recordsPerSec) + " records/sec)");
            
            System.out.println("\nGenerating 100 additional employees (Male, last name starts with 'F')...");
            List<Employee> additionalEmployees = DataGenerator.generateMaleEmployeesWithFLastName(100);
            employeeService.batchSave(additionalEmployees);
            
            System.out.println("Saved 100 additional employees");
            
            long totalCount = employeeService.count();
            System.out.println("\nTotal employees in database: " + totalCount);
        } catch (Exception e) {
            System.err.println("Error auto-filling data: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private void handleMode5(EmployeeService employeeService) {
        System.out.println("Mode 5: Query with time measurement...");
        
        try {
            System.out.println("Executing query: gender = 'Male' AND full_name LIKE 'F%'");
            
            long startTime = System.nanoTime();
            List<Employee> results = employeeService.findMaleWithLastNameStartingWithF();
            long endTime = System.nanoTime();
            
            long durationMs = (endTime - startTime) / 1_000_000;
            long durationNs = endTime - startTime;
            
            System.out.println("\nQuery Results:");
            System.out.println("  Found records: " + results.size());
            System.out.println("  Execution time: " + durationMs + " ms (" + durationNs + " ns)");
            
            if (results.size() > 0 && results.size() <= 20) {
                System.out.println("\nFirst " + results.size() + " records:");
                System.out.println("-".repeat(80));
                for (Employee emp : results) {
                    System.out.println("  " + emp.getFullName() + " | " + emp.getBirthDate() + 
                                     " | " + emp.getGender() + " | Age: " + emp.calculateAge());
                }
            } else if (results.size() > 20) {
                System.out.println("\nFirst 20 records:");
                System.out.println("-".repeat(80));
                for (int i = 0; i < 20; i++) {
                    Employee emp = results.get(i);
                    System.out.println("  " + emp.getFullName() + " | " + emp.getBirthDate() + 
                                     " | " + emp.getGender() + " | Age: " + emp.calculateAge());
                }
            }
        } catch (Exception e) {
            System.err.println("Error executing query: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private void handleMode6(SchemaService schemaService, EmployeeService employeeService) {
        System.out.println("Mode 6: Database optimization...");
        
        try {
            System.out.println("Measuring query time BEFORE optimization...");
            long startTimeBefore = System.nanoTime();
            List<Employee> resultsBefore = employeeService.findMaleWithLastNameStartingWithF();
            long endTimeBefore = System.nanoTime();
            long durationBefore = (endTimeBefore - startTimeBefore) / 1_000_000;
            
            System.out.println("  Found records: " + resultsBefore.size());
            System.out.println("  Execution time: " + durationBefore + " ms");
            
            System.out.println("\nCreating indexes...");
            schemaService.createIndexes();
            
            System.out.println("\nMeasuring query time AFTER optimization...");
            long startTimeAfter = System.nanoTime();
            List<Employee> resultsAfter = employeeService.findMaleWithLastNameStartingWithF();
            long endTimeAfter = System.nanoTime();
            long durationAfter = (endTimeAfter - startTimeAfter) / 1_000_000;
            
            System.out.println("  Found records: " + resultsAfter.size());
            System.out.println("  Execution time: " + durationAfter + " ms");
            
            System.out.println("\nOptimization Results:");
            System.out.println("  Time before: " + durationBefore + " ms");
            System.out.println("  Time after:  " + durationAfter + " ms");
            if (durationBefore > 0) {
                double improvement = ((double)(durationBefore - durationAfter) / durationBefore) * 100;
                System.out.println("  Improvement: " + String.format("%.2f", improvement) + "%");
                System.out.println("  Speedup: " + String.format("%.2f", (double)durationBefore / durationAfter) + "x");
            }
            
            System.out.println("\nIndexes created:");
            System.out.println("  - idx_gender: index on gender column");
            System.out.println("  - idx_full_name: index on full_name column");
            System.out.println("  - idx_gender_name: composite index on (gender, full_name)");
        } catch (Exception e) {
            System.err.println("Error optimizing database: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private static void printUsage() {
        System.out.println("Usage: java -jar ptmk-1.jar <mode> [arguments]");
        System.out.println("Modes:");
        System.out.println("  1 - Create table");
        System.out.println("  2 - Create employee record: <full_name> <birth_date> <gender>");
        System.out.println("  3 - Display all records");
        System.out.println("  4 - Auto-fill 1,000,000 records");
        System.out.println("  5 - Query with time measurement");
        System.out.println("  6 - Optimize database");
        System.out.println();
        System.out.println("Examples:");
        System.out.println("  java -jar ptmk-1.jar 1");
        System.out.println("  java -jar ptmk-1.jar 2 \"Ivanov Petr Sergeevich\" 2009-07-12 Male");
        System.out.println("  java -jar ptmk-1.jar 3");
        System.out.println("  java -jar ptmk-1.jar 4");
        System.out.println("  java -jar ptmk-1.jar 5");
        System.out.println("  java -jar ptmk-1.jar 6");
    }
}
