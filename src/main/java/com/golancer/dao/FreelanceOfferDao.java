package com.golancer.dao;

import com.golancer.data.model.FreelanceOffer;
import com.golancer.dto.freelanceOffer.OfferPreviewDto;
import com.golancer.exception.freelanceOffer.FreelanceOfferCreationException;
import com.golancer.exception.freelanceOffer.FreelanceOfferNotFoundException;
import com.golancer.exception.freelanceOffer.FreelanceOfferUpdateException;
import com.golancer.mapper.FreelanceOfferMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Repository;

import javax.sql.DataSource;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

@Slf4j
@Repository
public class FreelanceOfferDao extends BaseDao {

	private final FreelanceOfferMapper freelanceOfferMapper;

	public FreelanceOfferDao(DataSource dataSource, FreelanceOfferMapper freelanceOfferMapper) {
		super(dataSource);
		this.freelanceOfferMapper = freelanceOfferMapper;
	}

	public Long countByLangAndSearch(String lang, String search) throws SQLException {
		String query = "select count(1) from freelance_offers fo " +
				"where fo.language = ? and (fo.title ilike ? or fo.description ilike ?)";

		Connection connection = getConnection();
		try (PreparedStatement statement = connection.prepareStatement(query)) {
			statement.setString(1, lang.toUpperCase());
			statement.setString(2, "%" + search + "%");
			statement.setString(3, "%" + search + "%");

			try (ResultSet resultSet = statement.executeQuery()) {
				if (resultSet.next()) {
					return resultSet.getLong(1);
				}
			}
		} finally {
			releaseConnection(connection);
		}

		return 0L;
	}

	public FreelanceOffer findById(Long id) throws SQLException {
		FreelanceOffer freelanceOffer;
		String query = "select * from freelance_offers where id = ?";

		Connection connection = getConnection();
		try (PreparedStatement statement = connection.prepareStatement(query)) {
			 statement.setLong(1, id);

			try (ResultSet resultSet = statement.executeQuery()) {
				if (resultSet.next()) {
					freelanceOffer = freelanceOfferMapper.toEntity(resultSet);
				} else {
					throw new FreelanceOfferNotFoundException("Freelance offer with id " + id + " not found");
				}
			}
		} finally {
			releaseConnection(connection);
		}

		return freelanceOffer;
	}

	public List<FreelanceOffer> findAll() throws SQLException {
		List<FreelanceOffer> freelanceOffers = new ArrayList<>();
		String query = "select * from freelance_offers";

		Connection connection = getConnection();
		try (Statement statement = connection.createStatement();
			 ResultSet resultSet = statement.executeQuery(query)) {
			while (resultSet.next()) {
				freelanceOffers.add(freelanceOfferMapper.toEntity(resultSet));
			}
		} finally {
			releaseConnection(connection);
		}

		return freelanceOffers;
	}

	public List<OfferPreviewDto> findByLangSearchSort(String lang, String search, String sort) throws SQLException {
		List<OfferPreviewDto> result = new ArrayList<>();
		String query = "select fo.*, u.name as freelancer_name from freelance_offers fo " +
				"join users u on u.id = fo.freelancer_id " +
				"where fo.language = ? and (fo.title ilike ? or fo.description ilike ?) " +
				"order by fo.created_at ";

		if ("newest".equalsIgnoreCase(sort)) {
			query += "DESC";
		} else {
			query += "ASC";
		}

		Connection connection = getConnection();
		try (PreparedStatement statement = connection.prepareStatement(query)) {
			statement.setString(1, lang.toUpperCase());
			statement.setString(2, "%" + search + "%");
			statement.setString(3, "%" + search + "%");

			try (ResultSet resultSet = statement.executeQuery()) {
				while (resultSet.next()) {
					result.add(freelanceOfferMapper.toOfferPreviewDto(resultSet));
				}
			}
		} finally {
			releaseConnection(connection);
		}

		return result;
	}

	public List<OfferPreviewDto> findByLangSearchSortPaged(String lang, String search, String sort, Integer limit, Long offset) throws SQLException {
		List<OfferPreviewDto> result = new ArrayList<>();
		String query = "select fo.*, u.name as freelancer_name from freelance_offers fo " +
				"join users u on u.id = fo.freelancer_id " +
				"where fo.language = ? and (fo.title ilike ? or fo.description ilike ?) " +
				"order by fo.created_at ";
		query += "newest".equalsIgnoreCase(sort) ? "DESC " : "ASC ";
		query += "limit ? offset ?";

		lang = lang.toUpperCase();
		search = "%" + search + "%";

		Connection connection = getConnection();
		try (PreparedStatement statement = connection.prepareStatement(query)) {
			statement.setString(1, lang);
			statement.setString(2, search);
			statement.setString(3, search);
			statement.setInt(4, limit);
			statement.setLong(5, offset);

			try (ResultSet resultSet = statement.executeQuery()) {
				while (resultSet.next()) {
					result.add(freelanceOfferMapper.toOfferPreviewDto(resultSet));
				}
			}
		} finally {
			releaseConnection(connection);
		}

		return result;
	}

	public FreelanceOffer save(FreelanceOffer freelanceOffer) throws SQLException {
		String query = "insert into freelance_offers (title, description, freelancer_id, hourly_rate, status, language)" +
				" values (?, ?, ?, ?, ?, ?)";

		Connection connection = getConnection();
		try (PreparedStatement statement = connection.prepareStatement(query, Statement.RETURN_GENERATED_KEYS)) {
			statement.setString(1, freelanceOffer.getTitle());
			statement.setString(2, freelanceOffer.getDescription());
			statement.setLong(3, freelanceOffer.getFreelancerId());
			statement.setBigDecimal(4, freelanceOffer.getHourlyRate());
			statement.setString(5, freelanceOffer.getStatus().toString());
			statement.setString(6, freelanceOffer.getLanguage().toString());

			statement.executeUpdate();

			try (ResultSet resultSet = statement.getGeneratedKeys()) {
				if (resultSet.next()) {
					freelanceOffer.setId(resultSet.getLong(1));
				} else {
					throw new FreelanceOfferCreationException("Creating freelance offer failed, no id obtained");
				}
			}
		} finally {
			releaseConnection(connection);
		}

		return freelanceOffer;
	}

	public FreelanceOffer update(FreelanceOffer freelanceOffer) throws SQLException {
		String query = "update freelance_offers " +
				"set title = ?, description = ?, hourly_rate = ?, status = ?, language = ? " +
				"where id = ?";

		Connection connection = getConnection();
		try (PreparedStatement statement = connection.prepareStatement(query)) {
			statement.setString(1, freelanceOffer.getTitle());
			statement.setString(2, freelanceOffer.getDescription());
			statement.setBigDecimal(3, freelanceOffer.getHourlyRate());
			statement.setString(4, freelanceOffer.getStatus().toString());
			statement.setString(5, freelanceOffer.getLanguage().toString());
			statement.setLong(6, freelanceOffer.getId());

			if (statement.executeUpdate() == 0) {
				throw new FreelanceOfferUpdateException("Updating freelance offer failed, no rows affected");
			}
		} finally {
			releaseConnection(connection);
		}

		return freelanceOffer;
	}

	public void delete(Long id) throws SQLException {
		String query = "delete from freelance_offers where id = ?";

		Connection connection = getConnection();
		try (PreparedStatement statement = connection.prepareStatement(query)) {
			statement.setLong(1, id);

			int rowsAffected = statement.executeUpdate();

			if (rowsAffected == 0) {
				throw new FreelanceOfferNotFoundException("Deleting freelance offer with id " + id + " failed");
			}
		} finally {
			releaseConnection(connection);
		}
	}

}
