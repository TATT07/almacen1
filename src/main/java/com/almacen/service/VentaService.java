package com.almacen.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.almacen.entity.Articulo;
import com.almacen.entity.Cliente;
import com.almacen.entity.Venta;
import com.almacen.entity.VentaArticulo;
import com.almacen.repository.ArticuloRepository;
import com.almacen.repository.ClienteRepository;
import com.almacen.repository.VentaArticuloRepository;
import com.almacen.repository.VentaRepository;

import jakarta.transaction.Transactional;

@Service
public class VentaService {

	@Autowired
	private VentaRepository ventaRepository;

	@Autowired
	private VentaArticuloRepository ventaArtRepository;

	@Autowired
	private ClienteRepository clienteRepository;

	@Autowired
	private ArticuloRepository artRepository;


	public Venta guardar(Venta request) {
	    // Validar cliente
	    Cliente cliente = clienteRepository.findById(request.getCliente().getId())
	            .orElseThrow(() -> new RuntimeException("Cliente no encontrado con ID: " + request.getCliente().getId()));
	    
	    request.setCliente(cliente);
	    request.setFecha(LocalDateTime.now());

	    // Validar stock primero antes de modificar nada
	    for (VentaArticulo detalle : request.getDetalles()) {
	        Articulo articulo = artRepository.findById(detalle.getArticulo().getId())
	                .orElseThrow(() -> new RuntimeException("Artículo no encontrado con ID: " + detalle.getArticulo().getId()));

	        if (articulo.getCantidad() < detalle.getCantidad()) {
	            throw new RuntimeException("Stock insuficiente para el artículo con ID: " + articulo.getId());
	        }
	    }

	    // Ahora sí: ajustar stock y armar los detalles
	    for (VentaArticulo detalle : request.getDetalles()) {
	        Articulo articulo = artRepository.findById(detalle.getArticulo().getId()).get();

	        
	        detalle.setArticulo(articulo);
	        detalle.setVenta(request);
	        
	        articulo.setCantidad(articulo.getCantidad() - detalle.getCantidad());
	        artRepository.save(articulo);

	    }

	    return ventaRepository.save(request);
	}
	
	
	public List<Venta> listar() {
		return ventaRepository.findAll();
	}

	public Venta get(Integer id) {
		return ventaRepository.findById(id)
				.orElseThrow(() -> new RuntimeException("Venta no encontrada con ID: " + id));
	}

	public Venta actualizar(Integer id, Venta request) {
		Venta ventaExistente = ventaRepository.findById(id)
				.orElseThrow(() -> new RuntimeException("Venta no encontrada con ID: " + id));

		Cliente cliente = clienteRepository.findById(request.getCliente().getId()).orElseThrow(
				() -> new RuntimeException("Cliente no encontrado con ID: " + request.getCliente().getId()));

		ventaExistente.setCliente(cliente);
		ventaExistente.setFecha(LocalDateTime.now());
		ventaExistente.setValor(request.getValor());

		// Primero limpiar los detalles antiguos para evitar inconsistencias
		if (ventaExistente.getDetalles() != null) {
			ventaExistente.getDetalles().clear();
		} else {
			ventaExistente.setDetalles(new ArrayList<>());
		}
		
		// Validar stock primero antes de modificar nada
	    for (VentaArticulo detalle : request.getDetalles()) {
	        Articulo articulo = artRepository.findById(detalle.getArticulo().getId())
	                .orElseThrow(() -> new RuntimeException("Artículo no encontrado con ID: " + detalle.getArticulo().getId()));

	        if (articulo.getCantidad() < detalle.getCantidad()) {
	            throw new RuntimeException("Stock insuficiente para el artículo con ID: " + articulo.getId());
	        }
	    }

		for (VentaArticulo detalle : request.getDetalles()) {
			Articulo articulo = artRepository.findById(detalle.getArticulo().getId()).orElseThrow(
					() -> new RuntimeException("Artículo no encontrado con ID: " + detalle.getArticulo().getId()));

			detalle.setArticulo(articulo);
			detalle.setVenta(ventaExistente);

			ventaExistente.getDetalles().add(detalle);
			
			articulo.setCantidad(articulo.getCantidad() - detalle.getCantidad());
	        artRepository.save(articulo);
		}

		return ventaRepository.save(ventaExistente);
	}

	public boolean eliminar(Integer id) {
		if (ventaRepository.existsById(id)) {
			ventaRepository.deleteById(id);
			return true;
		}
		return false;
	}

}
