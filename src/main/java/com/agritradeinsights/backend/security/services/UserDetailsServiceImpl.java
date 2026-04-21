package com.agritradeinsights.backend.security.services;

import com.agritradeinsights.backend.entity.User;
import com.agritradeinsights.backend.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException; // Keep this exception type
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserDetailsServiceImpl implements UserDetailsService {

    @Autowired
    UserRepository userRepository;

    @Override
    @Transactional
    // Method signature parameter name is fixed by the interface, but we treat it as email
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        User user = userRepository.findByEmail(email) // Use findByEmail
                .orElseThrow(() -> new UsernameNotFoundException("User Not Found with email: " + email)); // Update message

        return UserDetailsImpl.build(user);
    }
}
