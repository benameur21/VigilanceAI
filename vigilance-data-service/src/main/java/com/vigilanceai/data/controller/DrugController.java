package com.vigilanceai.data.controller;

import com.vigilanceai.data.entity.Drug;
import com.vigilanceai.data.service.DrugService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/drugs")
public class DrugController {

    private final DrugService drugService;

    public DrugController(DrugService drugService) {
        this.drugService = drugService;
    }

    @GetMapping
    public List<Drug> getAll() {
        return drugService.findAll();
    }

    @GetMapping("/{id}")
    public Drug getById(@PathVariable Long id) {
        return drugService.findById(id);
    }

    @PostMapping
    public ResponseEntity<Drug> create(@Valid @RequestBody Drug drug) {
        return ResponseEntity.status(HttpStatus.CREATED).body(drugService.create(drug));
    }

    @PutMapping("/{id}")
    public Drug update(@PathVariable Long id, @Valid @RequestBody Drug drug) {
        return drugService.update(id, drug);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        drugService.delete(id);
    }
}
