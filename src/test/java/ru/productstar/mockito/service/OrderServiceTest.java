package ru.productstar.mockito.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.junit.jupiter.MockitoExtension;
import ru.productstar.mockito.ProductNotFoundException;
import ru.productstar.mockito.model.*;
import ru.productstar.mockito.repository.OrderRepository;
import ru.productstar.mockito.repository.ProductRepository;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class OrderServiceTest {

    private CustomerService customerService;
    private WarehouseService warehouseService;
    private OrderRepository orderRepository;
    private ProductRepository productRepository;
    private OrderService orderService;

    private Customer testCustomer;
    private Product testProduct;
    private Warehouse testWarehouse;
    private Stock testStock;
    private Order testOrder;

    @BeforeEach
    public void setUp() {
        customerService = mock(CustomerService.class);
        warehouseService = mock(WarehouseService.class);
        orderRepository = mock(OrderRepository.class);
        productRepository = mock(ProductRepository.class);
        orderService = new OrderService(customerService, warehouseService, orderRepository, productRepository);

        testCustomer = new Customer("Ivan");
        testCustomer.setId(0);

        testProduct = new Product("phone");
        testProduct.setId(0);

        testWarehouse = new Warehouse("Warehouse0", 30);
        testWarehouse.setId(0);

        testStock = new Stock(testProduct, 400, 5);

        testOrder = new Order(testCustomer);
        testOrder.setId(0);
    }

    @Test
    public void create_ExistingCustomer_ShouldCreateOrder() {
        String customerName = "Ivan";
        when(customerService.getOrCreate(customerName)).thenReturn(testCustomer);
        when(orderRepository.create(testCustomer)).thenReturn(testOrder);

        Order result = orderService.create(customerName);

        assertNotNull(result);
        assertEquals(testOrder, result);
        assertEquals(testCustomer, result.getCustomer());

        InOrder inOrder = inOrder(customerService, orderRepository);
        inOrder.verify(customerService, times(1)).getOrCreate(customerName);
        inOrder.verify(orderRepository, times(1)).create(testCustomer);
        verifyNoMoreInteractions(customerService, orderRepository);
    }

    @Test
    public void create_NewCustomer_ShouldCreateCustomerAndOrder() {
        String newCustomerName = "Oleg";
        Customer newCustomer = new Customer(newCustomerName);
        newCustomer.setId(3);
        
        // Создаём новый заказ для нового клиента
        Order newOrder = new Order(newCustomer);
        newOrder.setId(1);

        when(customerService.getOrCreate(newCustomerName)).thenReturn(newCustomer);
        when(orderRepository.create(newCustomer)).thenReturn(newOrder);

        Order result = orderService.create(newCustomerName);

        assertNotNull(result);
        assertEquals(newOrder, result);
        // Проверяем имя клиента в заказе
        assertEquals(newCustomerName, result.getCustomer().getName());
        assertEquals(newCustomer.getId(), result.getCustomer().getId());

        InOrder inOrder = inOrder(customerService, orderRepository);
        inOrder.verify(customerService, times(1)).getOrCreate(newCustomerName);
        inOrder.verify(orderRepository, times(1)).create(newCustomer);
        verifyNoMoreInteractions(customerService, orderRepository);
    }

    @Test
    public void addProduct_ExistingProductWithFastestDeliveryFalse_ShouldAddDelivery() throws ProductNotFoundException {
        String productName = "phone";
        int count = 2;
        boolean fastestDelivery = false;

        when(productRepository.getByName(productName)).thenReturn(testProduct);
        when(warehouseService.findWarehouse(productName, count)).thenReturn(testWarehouse);
        when(warehouseService.getStock(testWarehouse, productName)).thenReturn(testStock);
        when(orderRepository.addDelivery(eq(testOrder.getId()), any(Delivery.class))).thenReturn(testOrder);

        Order result = orderService.addProduct(testOrder, productName, count, fastestDelivery);

        assertNotNull(result);
        assertEquals(testOrder, result);

        verify(warehouseService, times(1)).findWarehouse(productName, count);
        verify(warehouseService, never()).findClosestWarehouse(productName, count);
        verify(productRepository, times(1)).getByName(productName);
        verify(warehouseService, times(1)).getStock(testWarehouse, productName);
        verify(orderRepository, times(1)).addDelivery(eq(testOrder.getId()), any(Delivery.class));
    }

    @Test
    public void addProduct_ExistingProductWithFastestDeliveryTrue_ShouldAddDeliveryWithClosestWarehouse() throws ProductNotFoundException {
        String productName = "phone";
        int count = 2;
        boolean fastestDelivery = true;

        when(productRepository.getByName(productName)).thenReturn(testProduct);
        when(warehouseService.findClosestWarehouse(productName, count)).thenReturn(testWarehouse);
        when(warehouseService.getStock(testWarehouse, productName)).thenReturn(testStock);
        when(orderRepository.addDelivery(eq(testOrder.getId()), any(Delivery.class))).thenReturn(testOrder);

        Order result = orderService.addProduct(testOrder, productName, count, fastestDelivery);

        assertNotNull(result);
        assertEquals(testOrder, result);

        verify(warehouseService, times(1)).findClosestWarehouse(productName, count);
        verify(warehouseService, never()).findWarehouse(productName, count);
        verify(productRepository, times(1)).getByName(productName);
        verify(warehouseService, times(1)).getStock(testWarehouse, productName);
        verify(orderRepository, times(1)).addDelivery(eq(testOrder.getId()), any(Delivery.class));
    }

    @Test
    public void addProduct_NonExistingProduct_ShouldThrowProductNotFoundException() {
        String productName = "tv";
        int count = 2;
        boolean fastestDelivery = false;

        when(warehouseService.findWarehouse(productName, count)).thenReturn(null);

        ProductNotFoundException exception = assertThrows(
                ProductNotFoundException.class,
                () -> orderService.addProduct(testOrder, productName, count, fastestDelivery)
        );

        assertEquals(productName + " not found", exception.getMessage());

        verify(orderRepository, never()).addDelivery(anyInt(), any(Delivery.class));
        verify(warehouseService, times(1)).findWarehouse(productName, count);
        verify(productRepository, never()).getByName(anyString());
        verify(warehouseService, never()).getStock(any(Warehouse.class), anyString());
    }

    @Test
    public void addProduct_ProductWithInsufficientQuantity_ShouldThrowProductNotFoundException() {
        String productName = "phone";
        int count = 10;
        boolean fastestDelivery = false;

        when(warehouseService.findWarehouse(productName, count)).thenReturn(null);

        ProductNotFoundException exception = assertThrows(
                ProductNotFoundException.class,
                () -> orderService.addProduct(testOrder, productName, count, fastestDelivery)
        );

        assertEquals(productName + " not found", exception.getMessage());

        verify(orderRepository, never()).addDelivery(anyInt(), any(Delivery.class));
        verify(warehouseService, times(1)).findWarehouse(productName, count);
        verify(productRepository, never()).getByName(anyString());
        verify(warehouseService, never()).getStock(any(Warehouse.class), anyString());
    }

    @Test
    public void addProduct_ShouldUpdateOrderTotalCorrectly() throws ProductNotFoundException {
        String productName = "phone";
        int count = 2;
        boolean fastestDelivery = false;
        long expectedTotal = 800;

        when(productRepository.getByName(productName)).thenReturn(testProduct);
        when(warehouseService.findWarehouse(productName, count)).thenReturn(testWarehouse);
        when(warehouseService.getStock(testWarehouse, productName)).thenReturn(testStock);

        Order realOrder = new Order(testCustomer);
        realOrder.setId(0);

        when(orderRepository.addDelivery(eq(realOrder.getId()), any(Delivery.class))).thenAnswer(invocation -> {
            Delivery delivery = invocation.getArgument(1);
            realOrder.addDelivery(delivery);
            return realOrder;
        });

        Order result = orderService.addProduct(realOrder, productName, count, fastestDelivery);

        assertNotNull(result);
        assertEquals(expectedTotal, result.getTotal());
    }

    @Test
    public void addProduct_ShouldUseCorrectPriceFromStock() throws ProductNotFoundException {
        String productName = "phone";
        int count = 2;
        boolean fastestDelivery = false;
        int expectedPrice = 400;

        Warehouse warehouseWithCorrectPrice = new Warehouse("Warehouse0", 30);
        warehouseWithCorrectPrice.setId(0);
        Stock correctStock = new Stock(testProduct, 400, 5);

        when(productRepository.getByName(productName)).thenReturn(testProduct);
        when(warehouseService.findWarehouse(productName, count)).thenReturn(warehouseWithCorrectPrice);
        when(warehouseService.getStock(warehouseWithCorrectPrice, productName)).thenReturn(correctStock);
        when(orderRepository.addDelivery(eq(testOrder.getId()), any(Delivery.class))).thenReturn(testOrder);

        orderService.addProduct(testOrder, productName, count, fastestDelivery);

        ArgumentCaptor<Delivery> deliveryCaptor = ArgumentCaptor.forClass(Delivery.class);
        verify(orderRepository).addDelivery(eq(testOrder.getId()), deliveryCaptor.capture());

        Delivery capturedDelivery = deliveryCaptor.getValue();
        assertEquals(expectedPrice, capturedDelivery.getPrice());
        assertEquals(count, capturedDelivery.getCount());
        assertEquals(testProduct, capturedDelivery.getProduct());
        assertEquals(warehouseWithCorrectPrice, capturedDelivery.getWarehouse());
    }
}
