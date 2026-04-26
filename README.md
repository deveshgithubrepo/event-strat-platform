# event-strat-platform
Code base for event strat platform

Running app locally : 

Docker and java 17 , should be installed

Step1 : Go to event-platform folder and run below command : This will start the docker container and spring app.

cd /Users/deveshsingh/event-platform && \
  (cd backend && mvn clean package -DskipTests) && \
  docker-compose up -d --build backend && \
  docker-compose logs -f backend

Step2: 

** node version should be 20 


Go to frontend folder inside event-platform folder and run below command: 

npm install 


npm run dev


** In case of any issues check with claude 