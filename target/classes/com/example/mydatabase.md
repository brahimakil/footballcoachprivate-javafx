we will use for the database , phpmysql , and now we are using java fx so we want to connect javafx to our db 

credentials of db 

username root 
password 
port defualt port(3306)
url or host localhost


db name , privatefootballsystem 

the idea:





i want a simple database in php mysql as following 


create table coaches{
coach id 
coach name 
coach age 
coach gender
///other related data for coach 

}

create table clients{
....

}

create table admins{
....}


and i want to add the ability for the admin to scheduale a coache with a client in a monthly sub , where he selects the days each week and the time in each day and from to hour and the price of session 
and finally the system will come out with a result of each client the training sessons he had , he could have with multiple coaches , and it will calculate his final bill according to the price of each session

and same for coach i could just type his name and then it would show all his sessions this month , and past 2 months and etc , and each month i can see the salary and the clients he has trained each session and edit his scheduale or add one if he doesnot have




i want to edit something there is no like monthly contract u miss understood me i meant that me as an admin , i can create a session ,select the coach and select the client , and set the date and time and then if i want i can set for example on next monday and next monday like 2 mondays upcoming (maybe i can make this through system code) but you understood me right ? like each client could have more than one coach at the same time and same for the coach





and here does the database save the total earnings of the coach from a specific client , and the total pay of the client to a specific coach , or the total payment of this client in general , or the total revenue of this coach in general
(we used indexes)




ok we dont need two columns called price client and payout coach , they will be the same column under name session price 



these are the promts i gave to chatgpt 5 and it gave me the following database :





-- === Core entities ===
CREATE TABLE coaches (
  coach_id INT AUTO_INCREMENT PRIMARY KEY,
  coach_name VARCHAR(100) NOT NULL,
  coach_age INT,
  coach_gender ENUM('Male','Female','Other'),
  phone VARCHAR(20),
  email VARCHAR(100) UNIQUE,
  specialty VARCHAR(100),
  created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE clients (
  client_id INT AUTO_INCREMENT PRIMARY KEY,
  client_name VARCHAR(100) NOT NULL,
  client_age INT,
  client_gender ENUM('Male','Female','Other'),
  phone VARCHAR(20),
  email VARCHAR(100) UNIQUE,
  created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE admins (
  admin_id INT AUTO_INCREMENT PRIMARY KEY,
  username VARCHAR(50) UNIQUE NOT NULL,
  password_hash VARCHAR(255) NOT NULL,
  full_name VARCHAR(100),
  created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- === Individual sessions (no contracts/subscriptions) ===
CREATE TABLE sessions (
  session_id INT AUTO_INCREMENT PRIMARY KEY,
  coach_id INT NOT NULL,
  client_id INT NOT NULL,
  start_at DATETIME NOT NULL,
  end_at   DATETIME NOT NULL,
  session_price DECIMAL(10,2) NOT NULL,     -- one price for both client payment & coach earning
  status ENUM('scheduled','completed','canceled','no_show') DEFAULT 'scheduled',
  billable BOOLEAN DEFAULT TRUE,           -- if false, exclude from billing/salary
  notes TEXT,
  created_by INT NOT NULL,                 -- admin_id
  created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  FOREIGN KEY (coach_id) REFERENCES coaches(coach_id),
  FOREIGN KEY (client_id) REFERENCES clients(client_id),
  FOREIGN KEY (created_by) REFERENCES admins(admin_id),
  INDEX idx_coach_time (coach_id, start_at),
  INDEX idx_client_time (client_id, start_at)
);

-- OPTIONAL: If you want to *group* auto-created repeating sessions for easy edits:
CREATE TABLE session_series (
  series_id INT AUTO_INCREMENT PRIMARY KEY,
  coach_id INT NOT NULL,
  client_id INT NOT NULL,
  start_date DATE NOT NULL,            -- date of first occurrence
  start_time TIME NOT NULL,
  end_time   TIME NOT NULL,
  day_of_week TINYINT NOT NULL,        -- 1=Mon ... 7=Sun
  repeat_every_weeks INT DEFAULT 1,    -- every N weeks (usually 1)
  occurrences INT DEFAULT 1,           -- how many to create (e.g., 2 Mondays)
  session_price DECIMAL(10,2) NOT NULL,
  active BOOLEAN DEFAULT TRUE,
  created_by INT NOT NULL,
  created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  FOREIGN KEY (coach_id) REFERENCES coaches(coach_id),
  FOREIGN KEY (client_id) REFERENCES clients(client_id),
  FOREIGN KEY (created_by) REFERENCES admins(admin_id)
);

-- Link sessions to their series (if you use session_series)
ALTER TABLE sessions
  ADD COLUMN series_id INT NULL,
  ADD CONSTRAINT fk_sessions_series
    FOREIGN KEY (series_id) REFERENCES session_series(series_id)
    ON DELETE SET NULL;
