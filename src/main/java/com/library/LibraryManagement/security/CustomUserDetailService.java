package com.library.LibraryManagement.security;

import com.library.LibraryManagement.entity.User;
import com.library.LibraryManagement.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.Locale;

@Service
public class CustomUserDetailService implements UserDetailsService {

    @Autowired
    UserRepository userRepository;

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        User user = userRepository.findByusername(username);
        if(user == null){
            throw new UsernameNotFoundException("User not found with username: " + username);
        }

        // The Role enum is lowercase to match the DB, while @PreAuthorize expects ROLE_ADMIN / ROLE_STAFF
        String authority = "ROLE_" + user.getRole().name().toUpperCase(Locale.ROOT);

        return new org.springframework.security.core.userdetails.User(
                user.getUsername(),
                user.getPassword(),
                Collections.singletonList(new SimpleGrantedAuthority(authority))
        );
    }
} 