package com.rest.service;

import com.rest.dto.CreateInventoryRequest;
import com.rest.dto.InventoryResponse;
import com.rest.dto.UpdateInventoryRequest;
import com.rest.entities.InventoryItem;
import com.rest.entities.PackageUnit;
import com.rest.entities.Unit;
import com.rest.repository.InventoryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

import static com.rest.entities.PackageUnit.*;

@Service
@RequiredArgsConstructor
@Transactional
public class InventoryServiceImpl implements InventoryService {

    private final InventoryRepository inventoryRepository;

    @Override
    public InventoryResponse create(CreateInventoryRequest request) {

        //validate inventory request
        validatePackage(request.getPackageUnit(),request.getPackageQuantity(),request.getUnit());

        if (request.getPackageQuantity() != null && request.getPackageUnit() == null) {
            throw new IllegalArgumentException(
                    "Package unit is required when package quantity is provided.");
        }

        if (request.getPackageQuantity() == null && request.getPackageUnit() != null) {
            throw new IllegalArgumentException(
                    "Package quantity is required when package unit is provided.");
        }

        InventoryItem item = getInventoryItem(request);

        InventoryItem savedItem = inventoryRepository.save(item);

        return convertToInventoryResponse(savedItem);
    }

    private static InventoryItem getInventoryItem(CreateInventoryRequest request) {
        InventoryItem item = new InventoryItem();

        item.setName(request.getName());
        item.setUnit(request.getUnit());

        // Stock starts from zero. Stock changes should go through StockService.
        item.setCurrentStock(BigDecimal.ZERO);

        item.setMinimumStock(request.getReorderLevel());
        item.setTrackingType(request.getTrackingType());
        item.setCategory(request.getCategory());
        item.setPackageQuantity(request.getPackageQuantity());
        item.setPackageUnit(request.getPackageUnit());
        item.setActive(true);
        return item;
    }

    @Override
    public InventoryResponse update(
            Long id,
            UpdateInventoryRequest request
    ) throws Exception {

        validatePackage(request.getPackageUnit(),request.getPackageQuantity(),request.getUnit());

        InventoryItem item = getEntity(id);

        item.setName(request.getName());
        item.setUnit(request.getUnit());
        item.setMinimumStock(request.getReorderLevel());
        item.setTrackingType(request.getTrackingType());
        item.setCategory(request.getCategory());
        item.setPackageQuantity(request.getPackageQuantity());
        item.setPackageUnit(request.getPackageUnit());
        item.setActive(request.getActive());

        InventoryItem savedItem = inventoryRepository.save(item);

        return convertToInventoryResponse(savedItem);
    }

    @Override
    @Transactional(readOnly = true)
    public InventoryResponse getById(Long id) throws Exception {
        return convertToInventoryResponse(getEntity(id));
    }

    @Override
    @Transactional(readOnly = true)
    public List<InventoryResponse> getAll() {
        return inventoryRepository
                .findByActiveTrue()
                .stream()
                .map(this::convertToInventoryResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<InventoryResponse> getLowStock() {
        return inventoryRepository
                .findLowStockItems()
                .stream()
                .map(this::convertToInventoryResponse)
                .toList();
    }

    @Override
    public void delete(Long id) throws Exception {
        InventoryItem item = getEntity(id);

        item.setActive(false);

        inventoryRepository.save(item);
    }

    private InventoryItem getEntity(Long id) throws Exception {
        return inventoryRepository
                .findById(id)
                .orElseThrow(() -> new Exception("Inventory item not found"));
    }

    private InventoryResponse convertToInventoryResponse(InventoryItem item) {

        BigDecimal currentStock = item.getCurrentStock() == null
                ? BigDecimal.ZERO
                : item.getCurrentStock();

        BigDecimal minimumStock = item.getMinimumStock() == null
                ? BigDecimal.ZERO
                : item.getMinimumStock();

        InventoryResponse response = new InventoryResponse();

        response.setId(item.getId());
        response.setName(item.getName());
        response.setUnit(item.getUnit());
        response.setCurrentStock(currentStock);
        response.setReorderLevel(minimumStock);
        response.setTrackingType(item.getTrackingType());
        response.setCategory(item.getCategory());
        response.setPackageQuantity(item.getPackageQuantity());
        response.setPackageUnit(item.getPackageUnit());
        response.setActive(Boolean.TRUE.equals(item.getActive()));
        response.setLowStock(currentStock.compareTo(minimumStock) <= 0);

        return response;
    }



    private void validatePackage(PackageUnit packageUnit,BigDecimal packageQuantity,Unit unit) {

        if (packageUnit == null &&
                packageQuantity == null) {
            return; // inventory without package tracking
        }

        if (packageUnit == null ||
                packageQuantity == null) {
            throw new IllegalArgumentException(
                    "Both package unit and package quantity are required.");
        }

        switch (unit) {

            case ML, LITRE -> {
                if (packageUnit != PackageUnit.BOTTLE &&
                        packageUnit != PackageUnit.CAN &&
                        packageUnit != CARTON) {
                    throw new IllegalArgumentException(
                            "Liquids can only use Bottle, Can or Carton as package unit.");
                }
            }

            case KG, GM -> {
                if (packageUnit != BAG &&
                        packageUnit != BOX) {
                    throw new IllegalArgumentException(
                            "Weight items can only use Bag or Box as package unit.");
                }
            }

            case PCS -> {
                if (packageUnit != BOX &&
                        packageUnit != CARTON) {
                    throw new IllegalArgumentException(
                            "Pieces can only use Box or Carton as package unit.");
                }
            }


            default -> {
            }
        }
    }
}