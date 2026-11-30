package edu.yeditepe.comp301.vehicle.service;

import edu.yeditepe.comp301.vehicle.client.PartsInventoryClient;
import edu.yeditepe.comp301.vehicle.dto.AppointmentRequest;
import edu.yeditepe.comp301.vehicle.entity.*;
import edu.yeditepe.comp301.vehicle.repository.*;
import org.springframework.stereotype.Service;

import java.math.*;
import java.util.*;

@Service
public class AppointmentService {
    private final CustomerRepository customers;
    private final VehicleRepository vehicles;
    private final ServiceAppointmentRepository appointments;
    private final PartsInventoryClient inventory;

    public AppointmentService(CustomerRepository c, VehicleRepository v, ServiceAppointmentRepository a, PartsInventoryClient i) {
        customers = c;
        vehicles = v;
        appointments = a;
        inventory = i;
    }

    public ServiceAppointment createAppointment(AppointmentRequest request) {
        Customer customer = customers.findById(request.customerId()).orElseThrow();
        Vehicle vehicle = vehicles.findById(request.vehicleId()).orElseThrow();

        if (!vehicle.getCustomer().getId().equals(customer.getId())) {
            throw new IllegalArgumentException("Vehicle does not belong to customer");
        }

        ServiceAppointment appointment = new ServiceAppointment(
                request.appointmentDate(),
                "SCHEDULED",
                customer,
                vehicle
        );

        BigDecimal total = BigDecimal.ZERO;
        for (AppointmentRequest.ItemRequest itemReq : request.items()) {
            PartsInventoryClient.PartResponse part = inventory.getPart(itemReq.partId());
            PartsInventoryClient.AvailabilityResponse avail = inventory.checkAvailability(itemReq.partId(), itemReq.quantity());

            if (!avail.available()) {
                throw new IllegalStateException("Part unavailable: " + itemReq.partId());
            }

            total = total.add(part.unitPrice().multiply(BigDecimal.valueOf(itemReq.quantity())));

            AppointmentItem item = new AppointmentItem(
                    itemReq.description(),
                    itemReq.partId(),
                    itemReq.quantity(),
                    part.unitPrice()

            );
            appointment.addItem(item);
        }

        appointment.setEstimatedTotal(total);
        return appointments.save(appointment);
    }

    public ServiceAppointment getAppointment(Long id) {
        return appointments.findById(id).orElseThrow();
    }

    public List<ServiceAppointment> byCustomer(Long id) {
        return appointments.findByCustomerIdJpql(id);
    }

    public List<ServiceAppointment> byVehicle(Long id) {
        return appointments.findByVehicleOrdered(id);
    }

    public BigDecimal totalForCustomer(Long id) {
        return appointments.totalByCustomer(id);
    }
}
