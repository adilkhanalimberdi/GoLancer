## DONE
- service details page fix (set visible hourly rate and fix order information displaying) [DONE]
- custom connection pool [DONE]
- 2 design patterns [DONE]
- business logic [DONE] (completing/canceling contracts is out-of-scope for MVP)
- localization [DONE]
- pagination [DONE]
- unit tests [DONE] (50+ coverage for DAO and Service layers)
- javadoc for public methods [DONE] (only for Service layer)
- meaningful logging [DONE]
- exception handling [DONE] (exceptions grouped by their types and domain)
- github repo & readme file [DONE]
- 3 design patterns [DONE] (Singleton, Factory, Strategy, and in fact im using lombok's Builder pattern)

## IN PROGRESS
- input validating [IN_PROGRESS]

## NOT STARTED
- adaptability


This project was written under the Java Development with AI course from EPAM x TechOrda x AstanaHub.
Huge thanks to organizers, mentors and trainers.

The project has a lot thing to do and to implement, and im going to do them as it goes.
So the first thing that needs to be implemented is adaptability I guess.

## THINGS TO DO
- service review system that allows clients to leave comments and ratings
- rating system for users, services/jobs and other actions within the system will affect to the rating
- email validating for users so they will not use non-existent emails
- email notification system
- add username to the users table in the database and implement access to the user profile page via the username
- contract management for both freelancer and client (contract termination, completion etc.)
- add updatedAt field to all tables and entities and implement service/job update feature
- chatting between users (client/freelancer) (this one is tough, here we need to use websocket)
- connecting card through Stripe API