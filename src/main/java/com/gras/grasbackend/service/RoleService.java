package com.gras.grasbackend.service;

import com.gras.grasbackend.entity.Role;
import com.gras.grasbackend.exception.ResourceNotFoundException;
import com.gras.grasbackend.repository.RoleRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class RoleService {
    private final RoleRepository roleRepository;

    public RoleService(RoleRepository roleRepository){
        this.roleRepository=roleRepository;
    }

    public List<Role> getAllRoles(){
        return roleRepository.findAll();
    }

    public Optional<Role> getRoleById(Long id){
        return roleRepository.findById(id);
    }

    public Role createRole(Role role){
        if (role.getNom() == null || role.getNom().isBlank()) {
            throw new IllegalArgumentException("Le nom du rôle est obligatoire");
        }
        role.setId(null);
        role.setNom(role.getNom().strip());
        return roleRepository.save(role);
    }

    public Role updateRole(Long id, Role changes) {
        Role role = roleRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Rôle introuvable"));
        if (changes.getNom() == null || changes.getNom().isBlank()) {
            throw new IllegalArgumentException("Le nom du rôle est obligatoire");
        }
        role.setNom(changes.getNom().strip());
        role.setDescription(changes.getDescription());
        return roleRepository.save(role);
    }

    public void deleteRole(Long id){
        roleRepository.deleteById(id);
    }
}
