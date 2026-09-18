import logging
import os

logger_source = "LOGGER"

archived_path = os.getenv("archived_logs_dir")
log_path = os.getenv("logging_dir")

def santize_name(name):
    return name.replace(":", "-").replace(" ", "_")

def archive_and_get_new():
    if not os.path.exists(log_path):
        return None
    with open(log_path, 'r') as f:
        fl = f.readline().strip()
    date = fl.split(" - ")[0]
    name = santize_name(date.split(",")[0])
    return name

def log(source : str, message : str, urgency : int = logging.INFO) -> None:
    logger = logging.getLogger(source)
    logger.log(level = logging.INFO, msg = message)

def critical(source : str, message : str):
    log(source, message, logging.CRITICAL)

def warning(source : str, message : str):
    log(source, message, logging.WARNING)

def error(source : str, message : str):
    log(source, message, logging.ERROR)

def set_up():
    name = archive_and_get_new()
    if name:
        os.makedirs(archived_path, exist_ok=True)
        path = f"{archived_path}\\log_{name}.log"
        os.replace(log_path, path)
    logging.basicConfig(filename = log_path,
                        level = logging.DEBUG,
                        filemode='w',
                        format = "%(asctime)s - %(levelname)s - %(name)s - %(message)s")
    logger = logging.getLogger(logger_source)
    logger.info("Finished Setting Up Logger")