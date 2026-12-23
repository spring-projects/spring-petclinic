
package org.springframework.samples.petclinic.owner;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.Assert;

@Service
public class OwnerService {

	private final OwnerRepository owners;

	public OwnerService(OwnerRepository owners) {
		this.owners = owners;
	}

	@Transactional(readOnly = true)
	public Owner findOwnerById(int ownerId) {
		Owner owner = owners.findById(ownerId)
			.orElseThrow(() -> new IllegalArgumentException("Owner not found with id: " + ownerId));
		// Initialize pets and their visits before the transaction closes.
		owner.getPets().forEach(pet -> pet.getVisits().size());

		return owner;
	}

	@Transactional(readOnly = true)
	public Page<Owner> findPaginatedForOwnersLastName(int page, String lastname) {
		int pageSize = 5;
		int validatedPage = Math.max(page, 1);

		Pageable pageable = PageRequest.of(validatedPage - 1, pageSize);

		Page<Owner> ownersResults = owners.findByLastNameStartingWith(lastname, pageable);

		ownersResults.forEach(owner -> owner.getPets().size());

		return ownersResults;
	}

	@Transactional
	public void updatePetDetails(Owner owner, Pet pet) {
		Integer id = pet.getId();
		Assert.state(id != null, "'pet.getId()' must not be null");

		Owner managedOwner = owners.findById(owner.getId())
			.orElseThrow(() -> new IllegalArgumentException("Owner not found: " + owner.getId()));

		Pet existingPet = managedOwner.getPet(id);

		if (existingPet != null) {
			existingPet.setName(pet.getName());
			existingPet.setBirthDate(pet.getBirthDate());
			existingPet.setType(pet.getType());
		}
		else {
			managedOwner.addPet(pet);
		}

		owners.saveAndFlush(managedOwner);
	}

	@Transactional(readOnly = true)
	public boolean isDuplicatePetName(int ownerId, String petName, Integer currentPetId) {
		Owner owner = owners.findById(ownerId)
			.orElseThrow(() -> new IllegalArgumentException("Owner not found: " + ownerId));

		Pet existingPet = owner.getPet(petName, false);

		return existingPet != null && !existingPet.getId().equals(currentPetId);
	}

	@Transactional
	public Owner saveOwner(Owner owner) {
		return owners.save(owner);
	}

	@Transactional
	public void addPetToOwner(Owner owner, Pet pet) {
		Owner managedOwner = owners.findById(owner.getId())
			.orElseThrow(() -> new IllegalArgumentException("Owner not found: " + owner.getId()));

		managedOwner.addPet(pet);
		owners.saveAndFlush(managedOwner);
	}

}
