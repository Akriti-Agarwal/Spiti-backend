package org.project.spiti_valley.auth.service;

import lombok.RequiredArgsConstructor;
import org.project.spiti_valley.auth.DTO.*;
import org.project.spiti_valley.auth.Exception.EmailAlreadyExistsException;
import org.project.spiti_valley.auth.Exception.InvalidCredentialsException;
import org.project.spiti_valley.auth.Exception.InvalidPasswordException;
import org.project.spiti_valley.auth.entity.User;
import org.project.spiti_valley.auth.repository.UserRepository;
import org.project.spiti_valley.auth.security.JwtService;
import org.project.spiti_valley.auth.entity.Traveller;
import org.project.spiti_valley.auth.entity.Trip;
import org.project.spiti_valley.auth.entity.TripRole;
import org.project.spiti_valley.auth.repository.TripMemberRepository;
import org.project.spiti_valley.auth.repository.TripRepository;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@RequiredArgsConstructor
@Service
public class AuthService {
    private final JwtService jwtService;

    private final UserRepository userRepository;
    private final TripRepository tripRepository;
    private final TripMemberRepository tripMemberRepository;
    private final PasswordEncoder passwordEncoder;

    public RegisterResponseDTO register(RegisterRequestDTO registerRequestDTO) {


        if(userRepository.existsByEmail(registerRequestDTO.getEmail()))
        {
            throw new EmailAlreadyExistsException(
                    "Email already exists: " + registerRequestDTO.getEmail()
            );
        }


        String encryptedPassword =
                passwordEncoder.encode(
                        registerRequestDTO.getPassword()
                );
        User newUser = new User();
        newUser.setEmail(registerRequestDTO.getEmail());
        newUser.setPassword(encryptedPassword);
        newUser.setName(registerRequestDTO.getName());
        newUser.setPhoneNumber(registerRequestDTO.getPhoneNumber());
        User savedUser = userRepository.save(newUser);
        Trip trip = tripRepository.findById(1L)
                .orElseThrow(
                        () -> new RuntimeException("Trip not found")
                );
        Traveller member = new Traveller();

        member.setTrip(trip);
        member.setTripRole(TripRole.TRAVELLER);
        member.setJoined_at(LocalDateTime.now());
        member.setTrip(trip);
        member.setUser(savedUser);
        tripMemberRepository.save(member);

        RegisterResponseDTO responseDTO =
                new RegisterResponseDTO(
                        savedUser.getName(),
                        savedUser.getPhoneNumber(),
                        savedUser.getEmail(),
                        savedUser.getId()
                );
        return responseDTO;
    }
    public LoginResponseDTO login(LoginRequestDTO loginRequestDTO) {
        User user = userRepository.findByEmail(loginRequestDTO.getEmail())
                .orElseThrow(() -> new InvalidCredentialsException("Invalid Username or Password"));

            if(!passwordEncoder.matches(
                    loginRequestDTO.getPassword(),
                    user.getPassword())){

                throw new InvalidCredentialsException("Invalid Username or Password");


            }
        String token = jwtService.generateToken(user.getEmail());
            return new LoginResponseDTO(token);

    }
    public List<RegisterResponseDTO> getAllTravellers() {

        List<User> users = userRepository.findAll();

        return users.stream()
                .map(user -> new RegisterResponseDTO(
                        user.getName(),
                        user.getPhoneNumber(),
                        user.getEmail(),
                        user.getId()
                ))
                .toList();
    }
    public UpdateProfileResponseDTO updateProfile(
            String email,
            UpdateProfileRequestDTO request) {

        User user = userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new UsernameNotFoundException("User not found"));

        user.setName(request.getName());
        user.setPhoneNumber(request.getPhoneNumber());
        userRepository.save(user);

        UpdateProfileResponseDTO dto = new UpdateProfileResponseDTO();
        dto.setName(user.getName());
        dto.setPhoneNumber(user.getPhoneNumber());
        return dto;
    }
    public void changePassword(String email,
                               ChangePasswordRequestDTO request) {

        User user = userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new UsernameNotFoundException("User not found"));

        // Verify old password
        if (!passwordEncoder.matches(request.getOldPassword(),
                user.getPassword())) {

            throw new InvalidPasswordException("Old password is incorrect");
        }

        // Encrypt new password
        user.setPassword(
                passwordEncoder.encode(request.getNewPassword())
        );

        userRepository.save(user);
    }
}
