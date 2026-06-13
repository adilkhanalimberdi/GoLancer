package com.golancer.dao;

import com.golancer.data.enums.Language;
import com.golancer.data.enums.ServiceStatus;
import com.golancer.data.model.FreelanceService;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Repository;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

@Repository
@AllArgsConstructor
public class FreelanceServiceDao {

	private final DataSource dataSource;

	public List<FreelanceService> findAll() throws SQLException {
		List<FreelanceService> list = new ArrayList<>();
		String query = "select * from freelance_services";

		try (Connection connection = dataSource.getConnection();
			 Statement statement = connection.createStatement();
			 ResultSet resultSet = statement.executeQuery(query)) {
			while (resultSet.next()) {
				FreelanceService freelanceService = FreelanceService.builder()
						.id(resultSet.getLong("id"))
						.title(resultSet.getString("title"))
						.description(resultSet.getString("description"))
						.freelancerId(resultSet.getLong("freelancer_id"))
						.hourlyRate(resultSet.getBigDecimal("hourly_rate"))
						.status(ServiceStatus.valueOf(resultSet.getString("status")))
						.language(Language.valueOf(resultSet.getString("language")))
						.build();

				list.add(freelanceService);
			}
		}

		return list;
	}

}
