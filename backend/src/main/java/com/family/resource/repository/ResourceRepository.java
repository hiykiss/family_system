package com.family.resource.repository;

import com.family.resource.entity.Resource;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;


@Repository
public interface ResourceRepository extends JpaRepository<Resource, Integer> {
    List<Resource> findByOwnerId(Integer ownerId);
    List<Resource> findByOwnerName(String ownerName);
    //List<Resource> findByCategory(String category);
   

    @Query("SELECT r FROM Resource r WHERE r.ownerName = :ownerName OR r.ownerId = :ownerId")
    List<Resource> findMyResources(@Param("ownerName") String ownerName, @Param("ownerId") Integer ownerId);

    List<Resource> findByOwnerNameAndCategory(String ownerName, String category);

    @Query("SELECT r FROM Resource r WHERE r.category = :category")
    List<Resource> findByCategory(@Param("category") String category);
}