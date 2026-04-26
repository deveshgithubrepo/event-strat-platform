package com.events.platform.exhibitor.service;

import com.events.platform.common.exception.BadRequestException;
import com.events.platform.common.exception.ConflictException;
import com.events.platform.common.exception.ResourceNotFoundException;
import com.events.platform.exhibitor.dto.ExhibitorDtos;
import com.events.platform.exhibitor.entity.*;
import com.events.platform.exhibitor.repository.BoothBookingRepository;
import com.events.platform.exhibitor.repository.BoothRepository;
import com.events.platform.user.repository.OrganizationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class BoothService {

    private final BoothRepository boothRepository;
    private final BoothBookingRepository bookingRepository;
    private final OrganizationRepository organizationRepository;
    private final ExhibitorService exhibitorService;

    @Transactional(readOnly = true)
    public Page<Booth> list(Long organizationId, Pageable pageable) {
        if (organizationId == null) return boothRepository.findAll(pageable);
        return boothRepository.findByOrganizationId(organizationId, pageable);
    }

    @Transactional(readOnly = true)
    public List<Booth> listAvailable(Long organizationId) {
        return boothRepository.findByOrganizationIdAndStatus(organizationId, BoothStatus.AVAILABLE);
    }

    @Transactional(readOnly = true)
    public Booth getById(Long id) {
        return boothRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Booth", id));
    }

    @Transactional
    public Booth create(Long organizationId, ExhibitorDtos.BoothCreate req) {
        if (boothRepository.findByCode(req.code()).isPresent()) {
            throw new ConflictException("Booth code already exists: " + req.code());
        }
        var org = organizationRepository.findById(organizationId)
                .orElseThrow(() -> new ResourceNotFoundException("Organization", organizationId));
        Booth booth = Booth.builder()
                .organization(org)
                .code(req.code())
                .zone(req.zone())
                .sizeSqm(req.sizeSqm())
                .priceCents(req.priceCents())
                .currency(req.currency() == null ? "USD" : req.currency())
                .status(BoothStatus.AVAILABLE)
                .build();
        return boothRepository.save(booth);
    }

    @Transactional
    public BoothBooking book(Long exhibitorId, ExhibitorDtos.BookingCreate req) {
        Exhibitor exhibitor = exhibitorService.getById(exhibitorId);
        Booth booth = getById(req.boothId());

        bookingRepository.findByBoothIdAndStatusIn(booth.getId(),
                List.of(BookingStatus.RESERVED, BookingStatus.PAID))
                .ifPresent(b -> { throw new ConflictException("Booth is already booked"); });

        if (booth.getStatus() != BoothStatus.AVAILABLE) {
            throw new BadRequestException("Booth is not available for booking");
        }

        BoothBooking booking = BoothBooking.builder()
                .booth(booth)
                .exhibitor(exhibitor)
                .status(BookingStatus.RESERVED)
                .notes(req.notes())
                .build();

        booth.setStatus(BoothStatus.RESERVED);
        BoothBooking saved = bookingRepository.save(booking);
        log.info("Booth booking created id={} exhibitor={} booth={}", saved.getId(), exhibitorId, booth.getCode());
        return saved;
    }

    @Transactional
    public void cancel(Long bookingId) {
        BoothBooking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("Booking", bookingId));
        if (booking.getStatus() == BookingStatus.PAID) {
            throw new BadRequestException("Paid booking — issue a refund first");
        }
        booking.setStatus(BookingStatus.CANCELLED);
        booking.getBooth().setStatus(BoothStatus.AVAILABLE);
    }

    @Transactional(readOnly = true)
    public List<BoothBooking> listBookingsForExhibitor(Long exhibitorId) {
        return bookingRepository.findByExhibitorId(exhibitorId);
    }

    @Transactional(readOnly = true)
    public BoothBooking getBooking(Long id) {
        return bookingRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Booking", id));
    }
}
