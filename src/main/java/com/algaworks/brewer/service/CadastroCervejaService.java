package com.algaworks.brewer.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.algaworks.brewer.model.Cerveja;
import com.algaworks.brewer.repository.Cervejas;
import com.algaworks.brewer.service.exception.ImpossivelExcluirEntidadeException;
import com.algaworks.brewer.storage.FotoStorage;

import jakarta.persistence.PersistenceException;

@Service
public class CadastroCervejaService {

	private final Cervejas cervejas;
	
	private final FotoStorage fotoStorage;

	CadastroCervejaService(Cervejas cervejas, FotoStorage fotoStorage) {
		this.cervejas = cervejas;
		this.fotoStorage = fotoStorage;
	}
	
	@Transactional
	public void salvar(Cerveja cerveja) {
		cervejas.save(cerveja);
	}
	
	@Transactional
	public void excluir(Cerveja cerveja) {
		try {
			String foto = cerveja.getFoto();
			cervejas.delete(cerveja);
			cervejas.flush();
			fotoStorage.excluir(foto);
		} catch (PersistenceException e) {
			throw new ImpossivelExcluirEntidadeException("Impossível apagar cerveja. Já foi usada em alguma venda.");
		}
	}
	
}
