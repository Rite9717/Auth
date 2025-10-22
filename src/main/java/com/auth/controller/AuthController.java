package com.auth.controller;

import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.auth.dao.Login;
import com.auth.dao.Register;
import com.auth.dao.Response;
import com.auth.entity.User;
import com.auth.repository.UserRepository;
import com.auth.util.JwtUtil;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    
    @Autowired
    private UserRepository userrepo;
    
    @Autowired
    private JwtUtil jwt;
    
    @Autowired
    private PasswordEncoder pass;
    
    @GetMapping("/test")
    public String test()
    {
    	return "OK";
    }
    
    @PostMapping("/register")
    public ResponseEntity<?> register(@RequestBody Register register) {
        Optional<User> existingUser = userrepo.findByEmail(register.getEmail());
        if (existingUser.isPresent()) {
            return ResponseEntity.badRequest().body("User already exists");
        }
        
        User user = new User();
        user.setEmail(register.getEmail());
        user.setName(register.getName());
        user.setPassword(pass.encode(register.getPassword()));
        user.setToken(null);
        
        // Generate token before saving
        String token = jwt.generateToken(user.getEmail(), user.getId(), user.getName());
        user.setToken(token);
        
        // Save user to database
        userrepo.save(user);
        
        // Create response
        Response response = new Response(token, user.getEmail(), user.getName(), user.getId());
        
        return ResponseEntity.ok().body(response);
    }
    
    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody Login login)
    {
    	Optional<User> finduser=userrepo.findByEmail(login.getEmail());
    	if(finduser.isEmpty())
    	{
    		return ResponseEntity.badRequest().body("User not found");
    	}
    	User user=finduser.get();
    	
    	if(!pass.matches(login.getPassword(),user.getPassword()))
    	{
    		return ResponseEntity.badRequest().body("Incorrect Password");
    	}
    	user.setToken(null);
    	String token=jwt.generateToken(user.getEmail(),user.getId(),user.getName());
    	user.setToken(token);
    	
    	Response response=new Response(token,user.getEmail(),user.getName(),user.getId());
    	return ResponseEntity.ok().body(response);
    }
    
    
}