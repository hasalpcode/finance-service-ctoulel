package com.hasalp.ctoulel_finance_service.service;


import com.hasalp.ctoulel_finance_service.client.MembreServiceClient;
import com.hasalp.ctoulel_finance_service.dto.VersementRequestDTO;
import com.hasalp.ctoulel_finance_service.dto.VersementResponseDTO;
import com.hasalp.ctoulel_finance_service.exception.BusinessException;
import com.hasalp.ctoulel_finance_service.exception.ResourceNotFoundException;
import com.hasalp.ctoulel_finance_service.mapper.VersementMapper;
import com.hasalp.ctoulel_finance_service.model.Versement;
import com.hasalp.ctoulel_finance_service.repository.VersementRepository;
import com.hasalp.ctoulel_finance_service.security.AuthenticatedUser;
import com.hasalp.ctoulel_finance_service.validator.VersementValidator;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class VersementServiceImpl implements VersementService {

    private final VersementRepository repository;
    private final VersementMapper mapper;
    private final VersementValidator validator;
    private final MembreServiceClient membreServiceClient;

    @Override
    @Transactional
    public List<VersementResponseDTO> create(VersementRequestDTO dto) {

        if (dto == null || dto.membreIds().isEmpty()) {
            throw new BusinessException("La liste des membres est obligatoire");
        }

        validator.validate(dto);

        List<Versement> versements = dto.membreIds().stream()
                .map(membreId -> mapper.toEntity(membreId, dto))
                .toList();

        List<Versement> saved = repository.saveAll(versements);
        // dateVersement est genere par Hibernate (@CreationTimestamp) au
        // moment de l'INSERT reel, pas au persist() : sans flush ici, le
        // champ reste null dans ces instances jusqu'au commit de la
        // transaction, donc toujours null dans la reponse de create().
        repository.flush();

        return saved.stream()
                .map(mapper::toDto)
                .toList();
    }



    @Override
    public List<VersementResponseDTO> getAll() {
        return repository.findAll()
                .stream()
                .map(mapper::toDto)
                .toList();
    }

    @Override
    public VersementResponseDTO getById(Long id) {
        return repository.findById(id)
                .map(mapper::toDto)
                .orElseThrow(() -> new ResourceNotFoundException("versement introuvable"));
    }


    @Override
    public List<VersementResponseDTO> getByMembreAndAnnee(Long membreId, Integer annee) {
        assertCanViewMembre(membreId);
        return repository.findByMembreIdAndAnnee(membreId, annee)
                .stream()
                .map(mapper::toDto)
                .toList();
    }

    /**
     * ADMIN/COMPTABLE consultent la situation de n'importe quel membre ; tout
     * autre role ne peut consulter que le membre associe a son propre compte
     * (resolu via member-service, le JWT ne portant pas directement le
     * membreId).
     */
    private void assertCanViewMembre(Long membreId) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        boolean isPrivileged = auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN") || a.getAuthority().equals("ROLE_COMPTABLE"));
        if (isPrivileged) {
            return;
        }

        AuthenticatedUser user = (AuthenticatedUser) auth.getPrincipal();
        Long ownMembreId = user.userId() != null ? membreServiceClient.findOwnMembreId(user.userId()) : null;
        if (ownMembreId == null || !ownMembreId.equals(membreId)) {
            throw new AccessDeniedException("Vous ne pouvez consulter que vos propres cotisations");
        }
    }


    @Transactional
    public VersementResponseDTO update(Long versementId, VersementRequestDTO dto) {

        Versement versement = repository.findById(versementId)
                .orElseThrow(() -> new ResourceNotFoundException("Versement introuvable"));

        mapper.updateEntityFromDto(dto, versement);

        return mapper.toDto(versement);
    }




    @Override
    public void delete(Long id) {
        Versement versement = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Versement introuvable"));

        repository.delete(versement);
    }

}

