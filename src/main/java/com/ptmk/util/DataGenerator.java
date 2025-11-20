package com.ptmk.util;

import com.ptmk.model.Employee;
import com.ptmk.model.Gender;
import com.github.javafaker.Faker;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class DataGenerator {
    private static final Faker faker = new Faker();
    private static final Random random = new Random();
    private static final String[] FIRST_LETTERS = "ABCDEFGHIJKLMNOPQRSTUVWXYZ".split("");

    public static List<Employee> generateEmployees(int count) {
        List<Employee> employees = new ArrayList<>();
        
        for (int i = 0; i < count; i++) {
            String firstName = faker.name().firstName();
            String lastName = generateLastNameWithUniformDistribution();
            String middleName = faker.name().firstName();
            String fullName = lastName + " " + firstName + " " + middleName;
            
            LocalDate birthDate = generateRandomBirthDate();
            Gender gender = random.nextBoolean() ? Gender.Male : Gender.Female;
            
            employees.add(new Employee(null, fullName, birthDate, gender));
        }
        
        return employees;
    }

    public static List<Employee> generateMaleEmployeesWithFLastName(int count) {
        List<Employee> employees = new ArrayList<>();
        
        for (int i = 0; i < count; i++) {
            String firstName = faker.name().firstName();
            String lastName = "F" + faker.name().lastName().substring(1);
            String middleName = faker.name().firstName();
            String fullName = lastName + " " + firstName + " " + middleName;
            
            LocalDate birthDate = generateRandomBirthDate();
            
            employees.add(new Employee(null, fullName, birthDate, Gender.Male));
        }
        
        return employees;
    }

    private static String generateLastNameWithUniformDistribution() {
        String firstLetter = FIRST_LETTERS[random.nextInt(FIRST_LETTERS.length)];
        String restOfName = faker.name().lastName().substring(1);
        return firstLetter + restOfName;
    }

    private static LocalDate generateRandomBirthDate() {
        java.util.Date date = faker.date().birthday(18, 70);
        return date.toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
    }
}

