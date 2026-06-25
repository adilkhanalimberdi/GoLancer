package com.golancer.dao;

import com.golancer.data.enums.ExperienceLevel;
import com.golancer.data.enums.JobStatus;
import com.golancer.data.enums.JobType;
import com.golancer.data.model.ClientJob;
import com.golancer.dto.clientJob.JobPreviewDto;
import com.golancer.exception.clientJob.ClientJobCreationException;
import com.golancer.exception.clientJob.ClientJobNotFoundException;
import com.golancer.exception.clientJob.ClientJobUpdateException;
import com.golancer.mapper.ClientJobMapper;
import org.springframework.stereotype.Repository;

import javax.sql.DataSource;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

@Repository
public class ClientJobDao extends BaseDao {

	private final ClientJobMapper clientJobMapper;

	public ClientJobDao(DataSource dataSource, ClientJobMapper clientJobMapper) {
		super(dataSource);
		this.clientJobMapper = clientJobMapper;
	}

	public Long countOpenJobsByFilter(
			String lang,
			String search,
			ExperienceLevel experienceLevel,
			JobType type
	) throws SQLException {
		String query = "select count(1) from client_jobs cj " +
				"where cj.status = 'OPEN' and cj.language = ? and ";
		query += (experienceLevel != null) ? "cj.experience_level = ? and " : "";
		query += (type != null) ? "cj.job_type = ? and " : "";
		query += "(cj.title ilike ? and cj.description ilike ?)";

		search = "%" + search + "%";

		Connection connection = getConnection();
		try (PreparedStatement statement = connection.prepareStatement(query)) {
			int index = 1;

			statement.setString(index++, lang.toUpperCase());

			if (experienceLevel != null) {
				statement.setString(index++, experienceLevel.name());
			}

			if (type != null) {
				statement.setString(index++, type.name());
			}

			statement.setString(index++, search);
			statement.setString(index, search);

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

	public ClientJob findById(Long id) throws SQLException {
		ClientJob clientJob;
		String query = "select * from client_jobs where id = ?";

		Connection connection = getConnection();
		try (PreparedStatement statement = connection.prepareStatement(query)) {
			statement.setLong(1, id);

			try (ResultSet resultSet = statement.executeQuery()) {
				if (resultSet.next()) {
					clientJob = clientJobMapper.toEntity(resultSet);
				} else {
					throw new ClientJobNotFoundException("Client job with id " + id + " not found");
				}
			}
		} finally {
			releaseConnection(connection);
		}

		return clientJob;
	}

	public List<ClientJob> findAll() throws SQLException {
		List<ClientJob> clientJobs = new ArrayList<>();
		String query = "select * from client_jobs";

		Connection connection = getConnection();
		try (Statement statement = connection.createStatement();
			 ResultSet resultSet = statement.executeQuery(query)) {
			while (resultSet.next()) {
				clientJobs.add(clientJobMapper.toEntity(resultSet));
			}
		} finally {
			releaseConnection(connection);
		}

		return clientJobs;
	}

	public List<ClientJob> findAllByClientId(Long clientId) throws SQLException {
		List<ClientJob> clientJobs = new ArrayList<>();
		String query = "select * from client_jobs where client_id = ?";

		Connection connection = getConnection();
		try (PreparedStatement statement = connection.prepareStatement(query)) {
			statement.setLong(1, clientId);

			try (ResultSet resultSet = statement.executeQuery()) {
				while (resultSet.next()) {
					clientJobs.add(clientJobMapper.toEntity(resultSet));
				}
			}
		} finally {
			releaseConnection(connection);
		}

		return clientJobs;
	}

	public List<JobPreviewDto> findPagedByFilters(
			String lang,
			String search,
			String sort,
			ExperienceLevel experienceLevel,
			JobType type,
			Integer limit,
			Long offset
	) throws SQLException {
		List<JobPreviewDto> result = new ArrayList<>();
		String query = "select cj.id as id, " +
				"       cj.title as title, " +
				"       cj.description as description, " +
				"       cj.job_type as job_type, " +
				"       cj.experience_level as experience_level, " +
				"       cj.budget as budget, " +
				"       cj.status as status, " +
				"       cj.created_at as created_at, " +
				"       cj.language as language " +
				"from client_jobs cj " +
				"where cj.status = 'OPEN' and cj.language = ? and ";
		query += (experienceLevel != null) ? "cj.experience_level = ? and " : "";
		query += (type != null) ? "cj.job_type = ? and " : "";
		query += "(cj.title ilike ? or cj.description ilike ?) ";
		query += "order by cj.created_at " + ("newest".equalsIgnoreCase(sort) ? "desc " : "asc ");
		query += "limit ? offset ?";

		lang = lang.toUpperCase();
		search = "%" + search + "%";

		Connection connection = getConnection();
		try (PreparedStatement statement = connection.prepareStatement(query)) {
			int index = 1;
			statement.setString(index++, lang);

			if (experienceLevel != null) {
				statement.setString(index++, experienceLevel.name());
			}
			if (type != null) {
				statement.setString(index++, type.name());
			}

			statement.setString(index++, search);
			statement.setString(index++, search);
			statement.setInt(index++, limit);
			statement.setLong(index, offset);

			try (ResultSet resultSet = statement.executeQuery()) {
				while (resultSet.next()) {
					result.add(clientJobMapper.toJobPreviewDto(resultSet));
				}
			}
		} finally {
			releaseConnection(connection);
		}

		return result;
	}

	public ClientJob save(ClientJob clientJob) throws SQLException {
		String query = "insert into client_jobs (title, description, client_id, job_type, experience_level, budget, status, language)" +
				"values (?, ?, ?, ?, ?, ?, ?, ?)";

		Connection connection = getConnection();
		try (PreparedStatement statement = connection.prepareStatement(query, Statement.RETURN_GENERATED_KEYS)) {
			statement.setString(1, clientJob.getTitle());
			statement.setString(2, clientJob.getDescription());
			statement.setLong(3, clientJob.getClientId());
			statement.setString(4, clientJob.getJobType().toString());
			statement.setString(5, clientJob.getExperienceLevel().toString());
			statement.setBigDecimal(6, clientJob.getBudget());
			statement.setString(7, clientJob.getStatus().toString());
			statement.setString(8, clientJob.getLanguage().toString());

			statement.executeUpdate();

			try (ResultSet generatedKeys = statement.getGeneratedKeys()) {
				if (generatedKeys.next()) {
					clientJob.setId(generatedKeys.getLong(1));
				} else {
					throw new ClientJobCreationException("Creating client job failed, no id obtained");
				}
			}

			return clientJob;
		} finally {
			releaseConnection(connection);
		}
	}

	public void updateStatus(Long jobId, JobStatus status) throws SQLException {
		String query = "update client_jobs " +
				"set status = ? " +
				"where id = ?";

		Connection connection = getConnection();
		try (PreparedStatement statement = connection.prepareStatement(query)) {
			statement.setString(1, status.name());
			statement.setLong(2, jobId);

			int rowsAffected = statement.executeUpdate();
			if (rowsAffected == 0) {
				throw new ClientJobUpdateException("Changing status for job failed, no rows affected");
			}
		} finally {
			releaseConnection(connection);
		}
	}

	public ClientJob update(ClientJob clientJob) throws SQLException {
		String query = "update client_jobs " +
				"set title = ?, description = ?, job_type = ?, experience_level = ?, budget = ?, status = ?, language = ? " +
				"where  id = ?";

		Connection connection = getConnection();
		try (PreparedStatement statement = connection.prepareStatement(query)) {
			statement.setString(1, clientJob.getTitle());
			statement.setString(2, clientJob.getDescription());
			statement.setString(3, clientJob.getJobType().toString());
			statement.setString(4, clientJob.getExperienceLevel().toString());
			statement.setBigDecimal(5, clientJob.getBudget());
			statement.setString(6, clientJob.getStatus().toString());
			statement.setString(7, clientJob.getLanguage().toString());
			statement.setLong(8, clientJob.getId());

			if (statement.executeUpdate() == 0) {
				throw new ClientJobUpdateException("Updating client job failed, no rows affected");
			}
		} finally {
			releaseConnection(connection);
		}

		return clientJob;
	}

	public void delete(Long id) throws SQLException {
		String query = "delete from client_jobs where id = ?";

		Connection connection = getConnection();
		try (PreparedStatement statement = connection.prepareStatement(query)) {
			statement.setLong(1, id);

			if (statement.executeUpdate() == 0) {
				throw new ClientJobNotFoundException("Deleting client job with id " + id + " failed");
			}
		} finally {
			releaseConnection(connection);
		}
	}

}
