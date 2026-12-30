package com.algaworks.brewer.repository.paginacao;

import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;

import jakarta.persistence.TypedQuery;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Root;

@Component
public class PaginacaoUtil {

	public void prepararPaginacao(TypedQuery<?> query, Pageable pageable) {
		int paginaAtual = pageable.getPageNumber();
		int totalRegistrosPorPagina = pageable.getPageSize();
		int primeiroRegistro = paginaAtual * totalRegistrosPorPagina;

		query.setFirstResult(primeiroRegistro);
		query.setMaxResults(totalRegistrosPorPagina);
	}

	public <T> void prepararOrdenacao(CriteriaQuery<T> criteria, CriteriaBuilder builder, Root<T> root, Pageable pageable) {
		Sort sort = pageable.getSort();
		if (sort.isSorted()) {
			Sort.Order order = sort.iterator().next();
			String property = order.getProperty();
			Path<?> path = resolverCaminho(root, property);
			criteria.orderBy(order.isAscending() ? builder.asc(path) : builder.desc(path));
		}
	}

	private Path<?> resolverCaminho(Root<?> root, String property) {
		String[] partes = property.split("\\.");
		Path<?> path = root;
		for (String parte : partes) {
			path = path.get(parte);
		}
		return path;
	}

}