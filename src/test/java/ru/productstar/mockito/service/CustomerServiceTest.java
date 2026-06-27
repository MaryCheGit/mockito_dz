package ru.productstar.mockito.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.junit.jupiter.MockitoExtension;
import ru.productstar.mockito.model.Customer;
import ru.productstar.mockito.repository.CustomerRepository;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class CustomerServiceTest {

    /**
     * Тест 1 - Получение покупателя "Ivan"
     * Проверки:
     * - очередность и точное количество вызовов каждого метода из CustomerRepository
     */
    @Test
    public void getOrCreate_ExistingCustomer_ShouldReturnExistingCustomer() {
        // Arrange
        CustomerRepository customerRepository = mock(CustomerRepository.class);
        CustomerService customerService = new CustomerService(customerRepository);
        
        String existingName = "Ivan";
        Customer existingCustomer = new Customer(existingName);
        existingCustomer.setId(0);
        
        when(customerRepository.getByName(existingName)).thenReturn(existingCustomer);
        
        // Act
        Customer result = customerService.getOrCreate(existingName);
        
        // Assert
        assertNotNull(result);
        assertEquals(existingName, result.getName());
        assertEquals(existingCustomer, result);
        
        // Проверка очередности и количества вызовов
        InOrder inOrder = inOrder(customerRepository);
        inOrder.verify(customerRepository, times(1)).getByName(existingName);
        inOrder.verify(customerRepository, never()).add(any(Customer.class));
        verify(customerRepository, times(1)).getByName(existingName);
        verify(customerRepository, never()).add(any(Customer.class));
        verifyNoMoreInteractions(customerRepository);
    }

    /**
     * Тест 2 - Получение покупателя "Oleg"
     * Проверки:
     * - очередность и точное количество вызовов каждого метода из CustomerRepository
     * - в метод getOrCreate была передана строка "Oleg"
     */
    @Test
    public void getOrCreate_NewCustomer_ShouldCreateAndReturnNewCustomer() {
        // Arrange
        CustomerRepository customerRepository = mock(CustomerRepository.class);
        CustomerService customerService = new CustomerService(customerRepository);
        
        String newName = "Oleg";
        Customer newCustomer = new Customer(newName);
        newCustomer.setId(3);
        
        when(customerRepository.getByName(newName)).thenReturn(null);
        when(customerRepository.add(any(Customer.class))).thenReturn(newCustomer);
        
        // Act
        Customer result = customerService.getOrCreate(newName);
        
        // Assert
        assertNotNull(result);
        assertEquals(newName, result.getName());
        assertEquals(newCustomer, result);
        
        // Проверка очередности и количества вызовов
        InOrder inOrder = inOrder(customerRepository);
        inOrder.verify(customerRepository, times(1)).getByName(newName);
        inOrder.verify(customerRepository, times(1)).add(any(Customer.class));
        verify(customerRepository, times(1)).getByName(newName);
        verify(customerRepository, times(1)).add(any(Customer.class));
        verifyNoMoreInteractions(customerRepository);
        
        // Проверка, что в метод getOrCreate была передана строка "Oleg"
        ArgumentCaptor<String> nameCaptor = ArgumentCaptor.forClass(String.class);
        verify(customerRepository).getByName(nameCaptor.capture());
        assertEquals(newName, nameCaptor.getValue());
    }
}