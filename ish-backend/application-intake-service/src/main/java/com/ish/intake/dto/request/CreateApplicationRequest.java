package com.ish.intake.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateApplicationRequest {

    @NotBlank(message = "Primary applicant first name is required")
    @Size(max = 100)
    private String firstName;

    @NotBlank(message = "Primary applicant last name is required")
    @Size(max = 100)
    private String lastName;

    @NotBlank(message = "Synthetic SSN is required")
    @Pattern(regexp = "^\\d{3}-?\\d{2}-?\\d{4}$", message = "Synthetic SSN must match 999-XX-XXXX or 9 digits")
    private String ssn;

    @NotNull(message = "Date of birth is required")
    @Past(message = "Date of birth must be in the past")
    private LocalDate dateOfBirth;

    @NotBlank(message = "Gender is required")
    @Size(max = 20)
    private String gender;

    @NotBlank(message = "Street address is required")
    @Size(max = 255)
    private String residentialAddressLine1;

    @Size(max = 255)
    private String residentialAddressLine2;

    @NotBlank(message = "City is required")
    @Size(max = 100)
    private String city;

    @NotBlank(message = "State is required")
    @Pattern(regexp = "^[A-Z]{2}$", message = "State must be a 2-letter uppercase code")
    private String state;

    @NotBlank(message = "ZIP code is required")
    @Pattern(regexp = "^\\d{5}(-\\d{4})?$", message = "ZIP code must be 5 digits or ZIP+4")
    private String zipCode;

    @NotBlank(message = "County is required")
    @Size(max = 100)
    private String county;

    @NotBlank(message = "Phone number is required")
    @Size(max = 20)
    private String phoneNumber;

    @NotBlank(message = "Email is required")
    @Email(message = "Valid email address is required")
    @Size(max = 150)
    private String email;

    @NotEmpty(message = "Select at least one benefit program")
    private List<String> programsRequested;

    private boolean usCitizen = true;
    private boolean pregnant = false;
    private boolean disabled = false;
    private boolean duplicateOverride = false;
}
