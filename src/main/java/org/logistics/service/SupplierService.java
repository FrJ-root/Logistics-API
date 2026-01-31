package org.logistics.service;

import org.logistics.repository.SupplierRepository;
import org.springframework.stereotype.Service;
import lombok.RequiredArgsConstructor;
import org.logistics.dto.SupplierDTO;
import org.logistics.entity.Supplier;
import java.util.List;

@Service
@RequiredArgsConstructor
public class SupplierService {

    private final SupplierRepository supplierRepo;

    public Supplier create(SupplierDTO dto) {
        Supplier supplier = Supplier.builder()
                .name(dto.getName())
                .contact(dto.getContactInfo())
                .build();
        return supplierRepo.save(supplier);
    }

    public List<Supplier> findAll() {
        return supplierRepo.findAll();
    }

    public Supplier findById(Long id) {
        return supplierRepo.findById(id)
                .orElseThrow(() -> new RuntimeException("Supplier not found"));
    }

    public Supplier update(Long id, SupplierDTO dto) {
        Supplier supplier = findById(id);
        if (dto.getName() != null)
            supplier.setName(dto.getName());
        if (dto.getContactInfo() != null)
            supplier.setContact(dto.getContactInfo());
        if (dto.getActive() != null)
            supplier.setActive(dto.getActive());
        return supplierRepo.save(supplier);
    }

    public void delete(Long id) {
        Supplier supplier = findById(id);
        supplierRepo.delete(supplier);
    }

    public Supplier toggleActive(Long id) {
        Supplier supplier = findById(id);
        supplier.setActive(!supplier.getActive());
        return supplierRepo.save(supplier);
    }

}