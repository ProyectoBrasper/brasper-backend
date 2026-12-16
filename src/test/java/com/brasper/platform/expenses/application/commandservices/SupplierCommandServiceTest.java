package com.brasper.platform.expenses.application.commandservices;

import com.brasper.platform.expenses.domain.model.commands.ChangeSupplierStatusCommand;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.brasper.platform.expenses.domain.model.aggregates.Supplier;
import com.brasper.platform.expenses.domain.model.commands.CreateSupplierCommand;
import com.brasper.platform.expenses.domain.model.commands.UpdateSupplierCommand;
import com.brasper.platform.expenses.domain.model.valueobjects.SupplierType;
import com.brasper.platform.expenses.domain.repositories.SupplierRepository;
import com.brasper.platform.shared.domain.model.valueobjects.Ruc;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class SupplierCommandServiceTest {

    private static final Ruc RUC = new Ruc("20123456789");

    private final SupplierRepository suppliers = mock(SupplierRepository.class);
    private final SupplierCommandService service = new SupplierCommandService(suppliers);

    private static CreateSupplierCommand company() {
        return new CreateSupplierCommand("Ferreteria Sur", RUC, SupplierType.COMPANY, null);
    }

    @Test
    void createsACompany() {
        when(suppliers.existsByRuc(RUC)).thenReturn(false);
        when(suppliers.save(any(Supplier.class))).thenAnswer(call -> call.getArgument(0));

        Supplier supplier = service.handle(company()).success().orElseThrow();

        assertThat(supplier.getRuc()).isEqualTo(RUC);
        assertThat(supplier.getType()).isEqualTo(SupplierType.COMPANY);
    }

    @Test
    void createsANaturalPersonWithoutRucAndSkipsTheDuplicateCheck() {
        when(suppliers.save(any(Supplier.class))).thenAnswer(call -> call.getArgument(0));

        Supplier supplier = service.handle(
                new CreateSupplierCommand("Juan", null, SupplierType.NATURAL_PERSON, null)).success().orElseThrow();

        assertThat(supplier.getRuc()).isNull();
        verify(suppliers, never()).existsByRuc(any());
    }

    @Test
    void rejectsADuplicateRucAndACompanyWithoutRuc() {
        when(suppliers.existsByRuc(RUC)).thenReturn(true);

        assertThat(service.handle(company()).failure()).contains(SupplierCommandFailure.DUPLICATE_RUC);
        assertThat(service.handle(new CreateSupplierCommand("Ferreteria", null, SupplierType.COMPANY, null)).failure())
                .contains(SupplierCommandFailure.RUC_REQUIRED_FOR_COMPANY);
        verify(suppliers, never()).save(any());
    }

    @Test
    void updateChangesNameAndPhoneOrReportsAMissingSupplier() {
        Supplier supplier = new Supplier(company());
        when(suppliers.findById(1L)).thenReturn(Optional.of(supplier));
        when(suppliers.findById(9L)).thenReturn(Optional.empty());
        when(suppliers.save(supplier)).thenReturn(supplier);

        Supplier updated = service.handle(new UpdateSupplierCommand(1L, "Ferreteria Norte", "999"))
                .success().orElseThrow();

        assertThat(updated.getBusinessName()).isEqualTo("Ferreteria Norte");
        assertThat(updated.getRuc()).isEqualTo(RUC);
        assertThat(service.handle(new UpdateSupplierCommand(9L, "X", null)).failure())
                .contains(SupplierCommandFailure.SUPPLIER_NOT_FOUND);
    }

    @Test
    void correctsRucAndTypeKeepingACompanyWithARuc() {
        Supplier person = new Supplier(new CreateSupplierCommand("Juan Perez", null, SupplierType.NATURAL_PERSON, null));
        Ruc taken = new Ruc("20999999999");
        when(suppliers.findById(2L)).thenReturn(Optional.of(person));
        when(suppliers.save(person)).thenReturn(person);
        when(suppliers.existsByRuc(taken)).thenReturn(true);
        when(suppliers.existsByRuc(RUC)).thenReturn(false);

        assertThat(service.handle(new UpdateSupplierCommand(2L, "Juan Perez", null, null, SupplierType.COMPANY)).failure())
                .contains(SupplierCommandFailure.RUC_REQUIRED_FOR_COMPANY);
        assertThat(service.handle(new UpdateSupplierCommand(2L, "Juan Perez", null, taken, SupplierType.COMPANY)).failure())
                .contains(SupplierCommandFailure.DUPLICATE_RUC);
        assertThat(person.getType()).isEqualTo(SupplierType.NATURAL_PERSON);

        Supplier updated = service.handle(new UpdateSupplierCommand(2L, "Perez EIRL", null, RUC, SupplierType.COMPANY))
                .success().orElseThrow();
        assertThat(updated.getType()).isEqualTo(SupplierType.COMPANY);
        assertThat(updated.getRuc()).isEqualTo(RUC);
    }

    @Test
    void deactivatesAndReactivatesASupplierOnlyFromTheOtherState() {
        Supplier supplier = new Supplier(company());
        when(suppliers.findById(1L)).thenReturn(Optional.of(supplier));
        when(suppliers.findById(9L)).thenReturn(Optional.empty());
        when(suppliers.save(supplier)).thenReturn(supplier);

        assertThat(service.handle(new ChangeSupplierStatusCommand(1L, false)).success().orElseThrow().isActive()).isFalse();
        assertThat(service.handle(new ChangeSupplierStatusCommand(1L, false)).failure())
                .contains(SupplierCommandFailure.SUPPLIER_ALREADY_INACTIVE);
        assertThat(service.handle(new ChangeSupplierStatusCommand(1L, true)).success().orElseThrow().isActive()).isTrue();
        assertThat(service.handle(new ChangeSupplierStatusCommand(1L, true)).failure())
                .contains(SupplierCommandFailure.SUPPLIER_ALREADY_ACTIVE);
        assertThat(service.handle(new ChangeSupplierStatusCommand(9L, true)).failure())
                .contains(SupplierCommandFailure.SUPPLIER_NOT_FOUND);
    }
}
