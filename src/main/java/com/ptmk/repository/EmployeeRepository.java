package com.ptmk.repository;

import com.ptmk.model.Employee;
import com.ptmk.model.Gender;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface EmployeeRepository extends JpaRepository<Employee, Long> {
    
    @Query("SELECT e FROM Employee e " +
           "WHERE e.id IN (SELECT MIN(e2.id) FROM Employee e2 GROUP BY e2.fullName, e2.birthDate) " +
           "ORDER BY e.fullName, e.birthDate")
    List<Employee> findAllUniqueSortedByName();
    
    @Query("SELECT e FROM Employee e WHERE e.gender = :gender AND e.fullName LIKE :prefix%")
    List<Employee> findByGenderAndFullNameStartingWith(Gender gender, String prefix);
}

