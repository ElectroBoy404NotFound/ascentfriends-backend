package me.nikunjdoke.nidofy.controllers.priv;

import java.util.ArrayList;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import me.nikunjdoke.nidofy.dtos.UpdateUserInfoDto;
import me.nikunjdoke.nidofy.exceptions.InvalidRequestException;
import me.nikunjdoke.nidofy.exceptions.UnprivilagedExpection;
import me.nikunjdoke.nidofy.exceptions.UserNotFoundException;
import me.nikunjdoke.nidofy.models.AuditAction;
import me.nikunjdoke.nidofy.models.User;
import me.nikunjdoke.nidofy.repositories.UserRepository;
import me.nikunjdoke.nidofy.services.AuditService;
import me.nikunjdoke.nidofy.services.UserAuthenticationService;
import me.nikunjdoke.nidofy.services.UserService;

@RestController
@RequestMapping("/admin/users")
public class AdminUserController {
	@Autowired
	private UserRepository userRepo;
	@Autowired
	private UserService userService;
	@Autowired
    private UserAuthenticationService authService;
	@Autowired
	private AuditService auditService;
	
	@GetMapping("/list")
    public ResponseEntity<List<User>> allUsers() {
		Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
		User currentUser = (User) authentication.getPrincipal();
		if(!currentUser.isAdmin())
			throw new UnprivilagedExpection("You aren't privilaged enough to do this!");
		
		List <User> users = userService.allUsers();
		return ResponseEntity.ok(users);
    }
	
	@PostMapping("/update")
	public ResponseEntity<User> updateUserInfo(@RequestBody UpdateUserInfoDto info) {
		Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
		User doer = (User) authentication.getPrincipal();
		if(!doer.isAdmin())
			throw new UnprivilagedExpection("You aren't privilaged enough to do this!");
		
		if(!userRepo.existsById(info.getUserid()))
			throw new UserNotFoundException("No user with id %d exists!".formatted(info.getUserid()));
		
		User actor = userRepo.findById(info.getUserid()).get();
		List<String> changed = new ArrayList<>();
		
		if(info.isAdmin() != null) {
			changed.add("isAdmin=" + info.isAdmin());
			actor.setIsAdmin(info.isAdmin());
		}
		if(info.getEmail() != null && !info.getEmail().equals(actor.getEmail())) {
			changed.add("email");
//			actor.setEmail(info.getEmail());
			if(userRepo.findByEmail(info.getEmail()) == null)
				actor.setEmail(info.getEmail());
			else throw new InvalidRequestException("An user with same email already exists!");
		}
		if(info.getPassword() != null) {
			changed.add("password");
			actor.setPassword(authService.getEncodedPassword(info.getPassword()));
		}
		if(info.getFullname() != null) {
			changed.add("fullname");
			actor.setFullname(info.getFullname());
		}
		if(info.getUsername() != null && !info.getUsername().equals(actor.getUsername())) {
			changed.add("username");
			if(userRepo.findByUsername(info.getUsername()) == null)
				actor.setUsername(info.getUsername());
			else throw new InvalidRequestException("An user with same username already exists!");
		}
		if(info.isEnabled() != null) {
			changed.add("enabled=" + info.isEnabled());
			actor.setEnabled(info.isEnabled());
		}
		
		userRepo.save(actor);
		auditService.log(AuditAction.ADMIN_USER_UPDATED, "User", actor.getId(), "target=%s changed=%s".formatted(actor.getUsername(), changed));
		
		return ResponseEntity.ok(actor);
	}
	
	@PostMapping("/activate/{id}")
	public ResponseEntity<User> activateUser(@PathVariable long id) {
		Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
		User currentUser = (User) authentication.getPrincipal();
		if(!currentUser.isAdmin())
			throw new UnprivilagedExpection("You aren't privilaged enough to do this!");

		User actor = userRepo.findById(id).orElseThrow(() -> new UserNotFoundException("No user with id %d exists!".formatted(id)));
		actor.setVerified(true);
		userRepo.save(actor);
		auditService.log(AuditAction.ADMIN_USER_UPDATED, "User", actor.getId(), "target=%s changed=[verified=true]".formatted(actor.getUsername()));

		return ResponseEntity.ok(actor);
	}

	@DeleteMapping("/delete/{id}")
	public ResponseEntity<User> deleteUser(@PathVariable long id) {
		Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
		User currentUser = (User) authentication.getPrincipal();
		if(!currentUser.isAdmin())
			throw new UnprivilagedExpection("You aren't privilaged enough to do this!");
		
		if(!userRepo.existsById(id))
			throw new UserNotFoundException("No user with id %d exists!".formatted(id));
		
		User actor = userRepo.findById(id).get();
		
		if(currentUser.getId() == actor.getId())
			throw new InvalidRequestException("You can't delete yourself!");
		
		userRepo.delete(actor);
		auditService.log(AuditAction.ADMIN_USER_DELETED, "User", actor.getId(), "username=%s email=%s".formatted(actor.getUsername(), actor.getEmail()));
		
		return ResponseEntity.ok(actor);
	}
}
