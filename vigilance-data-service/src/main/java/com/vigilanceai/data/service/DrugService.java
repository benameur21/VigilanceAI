package com.vigilanceai.data.service;

import com.vigilanceai.data.entity.Drug;
import com.vigilanceai.data.exception.ResourceNotFoundException;
import com.vigilanceai.data.repository.DrugRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class DrugService {

    private final DrugRepository drugRepository;

    public DrugService(DrugRepository drugRepository) {
        this.drugRepository = drugRepository;
    }

    public List<Drug> findAll() {
        return drugRepository.findAll();
    }

    public Drug findById(Long id) {
        return drugRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Drug not found with id: " + id));
    }

    @Transactional
    public Drug create(Drug drug) {
        drug.setId(null);
        return drugRepository.save(drug);
    }

    @Transactional
    public Drug update(Long id, Drug updated) {
        Drug existing = findById(id);
        existing.setName(updated.getName());
        existing.setActiveIngredient(updated.getActiveIngredient());
        existing.setTherapeuticClass(updated.getTherapeuticClass());
        existing.setManufacturer(updated.getManufacturer());
        return drugRepository.save(existing);
    }

    @Transactional
    public void delete(Long id) {
        Drug existing = findById(id);
        drugRepository.delete(existing);
    }
}
