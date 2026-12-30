package com.algaworks.brewer.repository.helper.usuario;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.hibernate.Hibernate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import com.algaworks.brewer.model.Grupo;
import com.algaworks.brewer.model.Usuario;
import com.algaworks.brewer.model.UsuarioGrupo;
import com.algaworks.brewer.repository.filter.UsuarioFilter;
import com.algaworks.brewer.repository.paginacao.PaginacaoUtil;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.TypedQuery;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;

public class UsuariosImpl implements UsuariosQueries {

	@PersistenceContext
	private EntityManager manager;

	private final PaginacaoUtil paginacaoUtil;

	UsuariosImpl(PaginacaoUtil paginacaoUtil) {
		this.paginacaoUtil = paginacaoUtil;
	}

	@Override
	public Optional<Usuario> porEmailEAtivo(String email) {
		return manager
				.createQuery("from Usuario where lower(email) = lower(:email) and ativo = true", Usuario.class)
				.setParameter("email", email).getResultList().stream().findFirst();
	}

	@Override
	public List<String> permissoes(Usuario usuario) {
		return manager.createQuery(
				"select distinct p.nome from Usuario u inner join u.grupos g inner join g.permissoes p where u = :usuario", String.class)
				.setParameter("usuario", usuario)
				.getResultList();
	}

	@Transactional(readOnly = true)
	@Override
	public Page<Usuario> filtrar(UsuarioFilter filtro, Pageable pageable) {
		CriteriaBuilder builder = manager.getCriteriaBuilder();
		CriteriaQuery<Usuario> criteria = builder.createQuery(Usuario.class);
		Root<Usuario> root = criteria.from(Usuario.class);

		Predicate[] predicates = criarRestricoes(filtro, builder, criteria, root);
		criteria.where(predicates);

		paginacaoUtil.prepararOrdenacao(criteria, builder, root, pageable);

		TypedQuery<Usuario> query = manager.createQuery(criteria);
		paginacaoUtil.prepararPaginacao(query, pageable);

		List<Usuario> filtrados = query.getResultList();
		filtrados.forEach(u -> Hibernate.initialize(u.getGrupos()));
		return new PageImpl<>(filtrados, pageable, total(filtro));
	}

	@Transactional(readOnly = true)
	@Override
	public Usuario buscarComGrupos(Long codigo) {
		String jpql = "select distinct u from Usuario u left join fetch u.grupos where u.codigo = :codigo";
		return manager.createQuery(jpql, Usuario.class)
				.setParameter("codigo", codigo)
				.getSingleResult();
	}

	private Long total(UsuarioFilter filtro) {
		CriteriaBuilder builder = manager.getCriteriaBuilder();
		CriteriaQuery<Long> criteria = builder.createQuery(Long.class);
		Root<Usuario> root = criteria.from(Usuario.class);

		Predicate[] predicates = criarRestricoes(filtro, builder, criteria, root);
		criteria.where(predicates);
		criteria.select(builder.count(root));

		return manager.createQuery(criteria).getSingleResult();
	}

	private Predicate[] criarRestricoes(UsuarioFilter filtro, CriteriaBuilder builder, CriteriaQuery<?> criteria, Root<Usuario> root) {
		List<Predicate> predicates = new ArrayList<>();

		if (filtro != null) {
			if (StringUtils.hasText(filtro.getNome())) {
				predicates.add(builder.like(
						builder.lower(root.get("nome")),
						"%" + filtro.getNome().toLowerCase() + "%"));
			}

			if (StringUtils.hasText(filtro.getEmail())) {
				predicates.add(builder.like(
						builder.lower(root.get("email")),
						filtro.getEmail().toLowerCase() + "%"));
			}

			if (filtro.getGrupos() != null && !filtro.getGrupos().isEmpty()) {
				List<Predicate> subqueries = new ArrayList<>();
				for (Long codigoGrupo : filtro.getGrupos().stream().mapToLong(Grupo::getCodigo).toArray()) {
					Subquery<Long> subquery = criteria.subquery(Long.class);
					Root<UsuarioGrupo> subRoot = subquery.from(UsuarioGrupo.class);
					subquery.select(subRoot.get("id").get("usuario").get("codigo"));
					subquery.where(builder.equal(subRoot.get("id").get("grupo").get("codigo"), codigoGrupo));

					subqueries.add(root.get("codigo").in(subquery));
				}

				predicates.add(builder.and(subqueries.toArray(new Predicate[0])));
			}
		}

		return predicates.toArray(new Predicate[0]);
	}

}