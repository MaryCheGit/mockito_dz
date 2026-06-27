package ru.productstar.mockito.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.junit.jupiter.MockitoExtension;
import ru.productstar.mockito.model.Product;
import ru.productstar.mockito.model.Stock;
import ru.productstar.mockito.model.Warehouse;
import ru.productstar.mockito.repository.WarehouseRepository;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class WarehouseServiceTest {

    private WarehouseRepository warehouseRepository;
    private WarehouseService warehouseService;

    private Product phone;
    private Product laptop;
    private Product printer;
    private Product monitor;
    private Product keyboard;

    private Warehouse warehouse0;
    private Warehouse warehouse1;
    private Warehouse warehouse2;

    @BeforeEach
    public void setUp() {
        warehouseRepository = mock(WarehouseRepository.class);
        warehouseService = new WarehouseService(warehouseRepository);

        // Создаём тестовые продукты
        phone = new Product("phone");
        phone.setId(0);
        laptop = new Product("laptop");
        laptop.setId(1);
        printer = new Product("printer");
        printer.setId(2);
        monitor = new Product("monitor");
        monitor.setId(3);
        keyboard = new Product("keyboard");
        keyboard.setId(4);

        // Создаём тестовые склады (как в реальном репозитории)
        warehouse0 = new Warehouse("Warehouse0", 30);
        warehouse0.setId(0);
        warehouse0.addStock(new Stock(phone, 400, 5));
        warehouse0.addStock(new Stock(laptop, 900, 3));
        warehouse0.addStock(new Stock(keyboard, 40, 10));

        warehouse1 = new Warehouse("Warehouse1", 20);
        warehouse1.setId(1);
        warehouse1.addStock(new Stock(phone, 380, 2));
        warehouse1.addStock(new Stock(laptop, 850, 1));
        warehouse1.addStock(new Stock(monitor, 300, 8));
        warehouse1.addStock(new Stock(keyboard, 40, 15));

        warehouse2 = new Warehouse("Warehouse2", 5);
        warehouse2.setId(2);
        warehouse2.addStock(new Stock(phone, 450, 3));
        warehouse2.addStock(new Stock(printer, 200, 4));
        warehouse2.addStock(new Stock(keyboard, 40, 15));
    }

    /**
     * Тест: поиск несуществующего товара
     */
    @Test
    public void findWarehouse_NonExistingProduct_ShouldReturnNull() {
        // Arrange
        String productName = "tv";
        int count = 1;

        when(warehouseRepository.all()).thenReturn(Arrays.asList(warehouse0, warehouse1, warehouse2));

        // Act
        Warehouse result = warehouseService.findWarehouse(productName, count);

        // Assert
        assertNull(result);

        verify(warehouseRepository, times(1)).all();
        verifyNoMoreInteractions(warehouseRepository);
    }

    /**
     * Тест: поиск существующего товара с достаточным количеством
     */
    @Test
    public void findWarehouse_ExistingProductWithEnoughQuantity_ShouldReturnFirstWarehouse() {
        // Arrange
        String productName = "phone";
        int count = 2;

        when(warehouseRepository.all()).thenReturn(Arrays.asList(warehouse0, warehouse1, warehouse2));

        // Act
        Warehouse result = warehouseService.findWarehouse(productName, count);

        // Assert
        assertNotNull(result);
        assertEquals(warehouse0, result); // Первый подходящий склад

        verify(warehouseRepository, times(1)).all();
        verifyNoMoreInteractions(warehouseRepository);
    }

    /**
     * Тест: поиск существующего товара с недостаточным количеством
     */
    @Test
    public void findWarehouse_ExistingProductWithInsufficientQuantity_ShouldReturnNull() {
        // Arrange
        String productName = "phone";
        int count = 10; // На всех складах меньше 10

        when(warehouseRepository.all()).thenReturn(Arrays.asList(warehouse0, warehouse1, warehouse2));

        // Act
        Warehouse result = warehouseService.findWarehouse(productName, count);

        // Assert
        assertNull(result);

        verify(warehouseRepository, times(1)).all();
        verifyNoMoreInteractions(warehouseRepository);
    }

    /**
     * Тест: поиск ближайшего склада с существующим товаром в достаточном количестве
     */
    @Test
    public void findClosestWarehouse_ExistingProductWithEnoughQuantity_ShouldReturnClosestWarehouse() {
        // Arrange
        String productName = "phone";
        int count = 2;

        when(warehouseRepository.all()).thenReturn(Arrays.asList(warehouse0, warehouse1, warehouse2));

        // Act
        Warehouse result = warehouseService.findClosestWarehouse(productName, count);

        // Assert
        assertNotNull(result);
        assertEquals(warehouse2, result); // Ближайший склад (distance = 5)
        assertEquals(5, result.getDistance());

        verify(warehouseRepository, times(1)).all();
        verifyNoMoreInteractions(warehouseRepository);
    }

    /**
     * Тест: поиск ближайшего склада с существующим товаром в недостаточном количестве
     */
    @Test
    public void findClosestWarehouse_ExistingProductWithInsufficientQuantity_ShouldReturnNull() {
        // Arrange
        String productName = "phone";
        int count = 10;

        when(warehouseRepository.all()).thenReturn(Arrays.asList(warehouse0, warehouse1, warehouse2));

        // Act
        Warehouse result = warehouseService.findClosestWarehouse(productName, count);

        // Assert
        assertNull(result);

        verify(warehouseRepository, times(1)).all();
        verifyNoMoreInteractions(warehouseRepository);
    }

    /**
     * Тест: поиск несуществующего товара через findClosestWarehouse
     */
    @Test
    public void findClosestWarehouse_NonExistingProduct_ShouldReturnNull() {
        // Arrange
        String productName = "tv";
        int count = 1;

        when(warehouseRepository.all()).thenReturn(Arrays.asList(warehouse0, warehouse1, warehouse2));

        // Act
        Warehouse result = warehouseService.findClosestWarehouse(productName, count);

        // Assert
        assertNull(result);

        verify(warehouseRepository, times(1)).all();
        verifyNoMoreInteractions(warehouseRepository);
    }

    /**
     * Тест: поиск существующего товара с достаточным количеством только на одном складе
     */
    @Test
    public void findClosestWarehouse_ProductAvailableOnlyOnOneWarehouse_ShouldReturnThatWarehouse() {
        // Arrange
        String productName = "printer";
        int count = 2;

        when(warehouseRepository.all()).thenReturn(Arrays.asList(warehouse0, warehouse1, warehouse2));

        // Act
        Warehouse result = warehouseService.findClosestWarehouse(productName, count);

        // Assert
        assertNotNull(result);
        assertEquals(warehouse2, result); // Только на warehouse2 есть printer

        verify(warehouseRepository, times(1)).all();
        verifyNoMoreInteractions(warehouseRepository);
    }

    /**
     * Тест: проверка порядка и количества вызовов WarehouseRepository
     */
    @Test
    public void findWarehouse_ShouldCallRepositoryAllOnce() {
        // Arrange
        String productName = "laptop";
        int count = 1;

        when(warehouseRepository.all()).thenReturn(Arrays.asList(warehouse0, warehouse1, warehouse2));

        // Act
        warehouseService.findWarehouse(productName, count);

        // Assert
        verify(warehouseRepository, times(1)).all();
        verifyNoMoreInteractions(warehouseRepository);
    }

    /**
     * Тест: проверка, что findClosestWarehouse вызывает repository.all() один раз
     */
    @Test
    public void findClosestWarehouse_ShouldCallRepositoryAllOnce() {
        // Arrange
        String productName = "keyboard";
        int count = 10;

        when(warehouseRepository.all()).thenReturn(Arrays.asList(warehouse0, warehouse1, warehouse2));

        // Act
        warehouseService.findClosestWarehouse(productName, count);

        // Assert
        verify(warehouseRepository, times(1)).all();
        verifyNoMoreInteractions(warehouseRepository);
    }

    /**
     * Тест: проверка работы getStock
     */
    @Test
    public void getStock_ExistingProduct_ShouldReturnStock() {
        // Arrange
        String productName = "phone";

        // Act
        Stock result = warehouseService.getStock(warehouse0, productName);

        // Assert
        assertNotNull(result);
        assertEquals(phone, result.getProduct());
        assertEquals(400, result.getPrice());
        assertEquals(5, result.getCount());
    }

    /**
     * Тест: проверка getStock для несуществующего продукта
     */
    @Test
    public void getStock_NonExistingProduct_ShouldReturnNull() {
        // Arrange
        String productName = "tv";

        // Act
        Stock result = warehouseService.getStock(warehouse0, productName);

        // Assert
        assertNull(result);
    }

    /**
     * Тест: findWarehouse с несколькими складами, проверка правильного расстояния
     */
    @Test
    public void findClosestWarehouse_ShouldRespectDistances() {
        // Arrange
        String productName = "keyboard";
        int count = 5;

        // Создаём склады с разными расстояниями
        Warehouse whClose = new Warehouse("Close", 1);
        whClose.setId(10);
        whClose.addStock(new Stock(keyboard, 40, 10));

        Warehouse whMedium = new Warehouse("Medium", 10);
        whMedium.setId(11);
        whMedium.addStock(new Stock(keyboard, 40, 10));

        Warehouse whFar = new Warehouse("Far", 50);
        whFar.setId(12);
        whFar.addStock(new Stock(keyboard, 40, 10));

        when(warehouseRepository.all()).thenReturn(Arrays.asList(whClose, whMedium, whFar));

        // Act
        Warehouse result = warehouseService.findClosestWarehouse(productName, count);

        // Assert
        assertNotNull(result);
        assertEquals(whClose, result);
        assertEquals(1, result.getDistance());

        verify(warehouseRepository, times(1)).all();
    }
}
